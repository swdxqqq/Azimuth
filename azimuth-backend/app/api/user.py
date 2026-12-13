from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session
from datetime import datetime, timezone
from app.database import get_db
from app.dependencies import get_current_user
from app.models.user import (
    User, UserPreference, FavoriteCountry, FavoriteFolder, FavoriteFolderCountry
)
from app.models.country import Country
from app.schemas.user import (
    PreferencesResponse,
    PreferencesUpdateRequest,
    FavoriteResponse,
    FavoriteListResponse,
    FavoriteItem,
    UserProfileResponse,
    FavoriteFolderCreateRequest,
    FavoriteFolderUpdateRequest,
    FavoriteFolderResponse,
    FavoriteFoldersResponse,
    FavoriteFolderActionResponse,
    FavoriteFolderDeleteResponse,
)
from app.schemas.recommend import TemperaturePreference

router = APIRouter(prefix="/user", tags=["User"])


def _favorite_item(country: Country, added_at: datetime) -> FavoriteItem:
    return FavoriteItem(
        id=country.id,
        name=country.name,
        code=country.code,
        capital=country.capital,
        flag_url=country.flag_url,
        region=country.region,
        added_at=added_at,
    )


@router.get("/profile", response_model=UserProfileResponse)
def get_profile(current_user: User = Depends(get_current_user)):
    return UserProfileResponse(email=current_user.email)


@router.get("/preferences", response_model=PreferencesResponse)
def get_preferences(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    prefs = db.query(UserPreference).filter(UserPreference.user_id == current_user.id).all()
    temperature_preference = None
    if current_user.temperature_enabled is not None and current_user.temperature_target is not None:
        temperature_preference = TemperaturePreference(
            target=current_user.temperature_target,
            enabled=current_user.temperature_enabled,
        )

    return PreferencesResponse(
        preferences=[
            {
                "metric": p.metric_type,
                "priority": p.priority,
                "enabled": p.enabled
            }
            for p in prefs
        ],
        temperature_preference=temperature_preference,
        updated_at=current_user.preferences_updated_at
    )


@router.put("/preferences", response_model=PreferencesResponse)
def update_preferences(
    request: PreferencesUpdateRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    db.query(UserPreference).filter(UserPreference.user_id == current_user.id).delete()
    
    for pref in request.preferences:
        user_pref = UserPreference(
            user_id=current_user.id,
            metric_type=pref.metric,
            priority=pref.priority,
            enabled=pref.enabled
        )
        db.add(user_pref)
    
    if request.temperature_preference is None:
        current_user.temperature_target = None
        current_user.temperature_enabled = None
    else:
        current_user.temperature_target = request.temperature_preference.target
        current_user.temperature_enabled = request.temperature_preference.enabled
    current_user.preferences_updated_at = datetime.now(timezone.utc)

    db.commit()
    db.refresh(current_user)
    
    return PreferencesResponse(
        preferences=request.preferences,
        temperature_preference=request.temperature_preference,
        updated_at=current_user.preferences_updated_at
    )


@router.get("/favorites", response_model=FavoriteListResponse)
def get_favorites(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    favorites = db.query(FavoriteCountry).filter(FavoriteCountry.user_id == current_user.id).all()
    
    items = []
    for fav in favorites:
        country = db.query(Country).filter(Country.id == fav.country_id).first()
        if country:
            items.append(FavoriteItem(
                id=country.id,
                name=country.name,
                code=country.code,
                capital=country.capital,
                flag_url=country.flag_url,
                region=country.region,
                added_at=fav.created_at
            ))
    
    return FavoriteListResponse(
        favorites=items,
        total=len(items)
    )


@router.post("/favorites/{country_id}", response_model=FavoriteResponse)
def add_favorite(
    country_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    country = db.query(Country).filter(Country.id == country_id).first()
    if not country:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Country not found"
        )
    
    existing = db.query(FavoriteCountry).filter(
        FavoriteCountry.user_id == current_user.id,
        FavoriteCountry.country_id == country_id
    ).first()
    
    if existing:
        return FavoriteResponse(
            message="Country already in favorites",
            country_id=country_id,
            added_at=existing.created_at
        )
    
    favorite = FavoriteCountry(
        user_id=current_user.id,
        country_id=country_id
    )
    db.add(favorite)
    db.commit()
    db.refresh(favorite)
    
    return FavoriteResponse(
        message="Country added to favorites",
        country_id=country_id,
        added_at=favorite.created_at
    )


@router.delete("/favorites/{country_id}", response_model=FavoriteResponse)
def remove_favorite(
    country_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db)
):
    favorite = db.query(FavoriteCountry).filter(
        FavoriteCountry.user_id == current_user.id,
        FavoriteCountry.country_id == country_id
    ).first()
    
    if not favorite:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Country not in favorites"
        )
    
    db.delete(favorite)
    db.commit()
    
    return FavoriteResponse(
        message="Country removed from favorites",
        country_id=country_id
    )


@router.get("/folders", response_model=FavoriteFoldersResponse)
def get_favorite_folders(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    system_favorites = (
        db.query(FavoriteCountry, Country)
        .join(Country, Country.id == FavoriteCountry.country_id)
        .filter(FavoriteCountry.user_id == current_user.id)
        .order_by(FavoriteCountry.created_at.desc())
        .all()
    )
    folders = [
        FavoriteFolderResponse(
            id=0,
            name="Favorites",
            countries=[_favorite_item(country, favorite.created_at) for favorite, country in system_favorites],
            total=len(system_favorites),
        )
    ]
    custom_folders = (
        db.query(FavoriteFolder)
        .filter(FavoriteFolder.user_id == current_user.id)
        .order_by(FavoriteFolder.created_at, FavoriteFolder.id)
        .all()
    )
    for folder in custom_folders:
        memberships = (
            db.query(FavoriteFolderCountry, Country)
            .join(Country, Country.id == FavoriteFolderCountry.country_id)
            .filter(FavoriteFolderCountry.folder_id == folder.id)
            .order_by(FavoriteFolderCountry.created_at.desc())
            .all()
        )
        countries = [_favorite_item(country, membership.created_at) for membership, country in memberships]
        folders.append(
            FavoriteFolderResponse(
                id=folder.id,
                name=folder.name,
                countries=countries,
                total=len(countries),
            )
        )
    return FavoriteFoldersResponse(folders=folders)


@router.post("/folders", response_model=FavoriteFolderResponse, status_code=status.HTTP_201_CREATED)
def create_favorite_folder(
    request: FavoriteFolderCreateRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    name = request.name.strip()
    existing = db.query(FavoriteFolder).filter(
        FavoriteFolder.user_id == current_user.id,
        FavoriteFolder.name == name,
    ).first()
    if existing:
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="A folder with this name already exists")
    folder = FavoriteFolder(user_id=current_user.id, name=name)
    db.add(folder)
    db.commit()
    db.refresh(folder)
    return FavoriteFolderResponse(id=folder.id, name=folder.name, countries=[], total=0)


@router.put("/folders/{folder_id}", response_model=FavoriteFolderResponse)
def update_favorite_folder(
    folder_id: int,
    request: FavoriteFolderUpdateRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    if folder_id == 0:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="System favorites cannot be renamed")
    folder = db.query(FavoriteFolder).filter(
        FavoriteFolder.id == folder_id,
        FavoriteFolder.user_id == current_user.id,
    ).first()
    if not folder:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Folder not found")
    duplicate = db.query(FavoriteFolder).filter(
        FavoriteFolder.user_id == current_user.id,
        FavoriteFolder.name == request.name,
        FavoriteFolder.id != folder_id,
    ).first()
    if duplicate:
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="A folder with this name already exists")

    folder.name = request.name
    db.commit()
    db.refresh(folder)
    memberships = (
        db.query(FavoriteFolderCountry, Country)
        .join(Country, Country.id == FavoriteFolderCountry.country_id)
        .filter(FavoriteFolderCountry.folder_id == folder_id)
        .order_by(FavoriteFolderCountry.created_at.desc())
        .all()
    )
    countries = [_favorite_item(country, membership.created_at) for membership, country in memberships]
    return FavoriteFolderResponse(
        id=folder.id,
        name=folder.name,
        countries=countries,
        total=len(countries),
    )


@router.delete("/folders/{folder_id}", response_model=FavoriteFolderDeleteResponse)
def delete_favorite_folder(
    folder_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    if folder_id == 0:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="System favorites cannot be deleted")
    folder = db.query(FavoriteFolder).filter(
        FavoriteFolder.id == folder_id,
        FavoriteFolder.user_id == current_user.id,
    ).first()
    if not folder:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Folder not found")
    db.delete(folder)
    db.commit()
    return FavoriteFolderDeleteResponse(message="Folder deleted", folder_id=folder_id)


@router.post(
    "/folders/{folder_id}/countries/{country_id}",
    response_model=FavoriteFolderActionResponse,
)
def add_country_to_folder(
    folder_id: int,
    country_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    if folder_id == 0:
        country = db.query(Country).filter(Country.id == country_id).first()
        if not country:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Country not found")
        favorite = db.query(FavoriteCountry).filter(
            FavoriteCountry.user_id == current_user.id,
            FavoriteCountry.country_id == country_id,
        ).first()
        if not favorite:
            db.add(FavoriteCountry(user_id=current_user.id, country_id=country_id))
            db.commit()
        return FavoriteFolderActionResponse(
            message="Country added to favorites", folder_id=0, country_id=country_id
        )

    folder = db.query(FavoriteFolder).filter(
        FavoriteFolder.id == folder_id,
        FavoriteFolder.user_id == current_user.id,
    ).first()
    if not folder:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Folder not found")
    if not db.query(Country).filter(Country.id == country_id).first():
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Country not found")
    membership = db.query(FavoriteFolderCountry).filter(
        FavoriteFolderCountry.folder_id == folder_id,
        FavoriteFolderCountry.country_id == country_id,
    ).first()
    if not membership:
        db.add(FavoriteFolderCountry(folder_id=folder_id, country_id=country_id))
        db.commit()
    return FavoriteFolderActionResponse(
        message="Country added to folder", folder_id=folder_id, country_id=country_id
    )


@router.delete(
    "/folders/{folder_id}/countries/{country_id}",
    response_model=FavoriteFolderActionResponse,
)
def remove_country_from_folder(
    folder_id: int,
    country_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    if folder_id == 0:
        favorite = db.query(FavoriteCountry).filter(
            FavoriteCountry.user_id == current_user.id,
            FavoriteCountry.country_id == country_id,
        ).first()
        if not favorite:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Country not in favorites")
        db.delete(favorite)
        db.commit()
        return FavoriteFolderActionResponse(
            message="Country removed from favorites", folder_id=0, country_id=country_id
        )

    folder = db.query(FavoriteFolder).filter(
        FavoriteFolder.id == folder_id,
        FavoriteFolder.user_id == current_user.id,
    ).first()
    if not folder:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Folder not found")
    membership = db.query(FavoriteFolderCountry).filter(
        FavoriteFolderCountry.folder_id == folder_id,
        FavoriteFolderCountry.country_id == country_id,
    ).first()
    if not membership:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Country not in folder")
    db.delete(membership)
    db.commit()
    return FavoriteFolderActionResponse(
        message="Country removed from folder", folder_id=folder_id, country_id=country_id
    )
