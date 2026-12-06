from pydantic import BaseModel, EmailStr, Field, constr
from typing import List, Optional
from datetime import datetime
from app.schemas.recommend import Preference, TemperaturePreference


class UserProfileResponse(BaseModel):
    email: EmailStr


class PreferencesResponse(BaseModel):
    preferences: List[Preference]
    temperature_preference: Optional[TemperaturePreference] = None
    updated_at: Optional[datetime] = None


class PreferencesUpdateRequest(BaseModel):
    preferences: List[Preference]
    temperature_preference: Optional[TemperaturePreference] = None


class FavoriteItem(BaseModel):
    id: int
    name: str
    code: str
    capital: str
    flag_url: str
    region: str = ""
    added_at: datetime


class FavoriteResponse(BaseModel):
    message: str
    country_id: int
    added_at: Optional[datetime] = None


class FavoriteListResponse(BaseModel):
    favorites: List[FavoriteItem]
    total: int


class FavoriteFolderCreateRequest(BaseModel):
    name: constr(strip_whitespace=True, min_length=1, max_length=20)


class FavoriteFolderUpdateRequest(BaseModel):
    name: constr(strip_whitespace=True, min_length=1, max_length=20)


class FavoriteFolderResponse(BaseModel):
    id: int
    name: str
    countries: List[FavoriteItem]
    total: int


class FavoriteFoldersResponse(BaseModel):
    folders: List[FavoriteFolderResponse]


class FavoriteFolderActionResponse(BaseModel):
    message: str
    folder_id: int
    country_id: int


class FavoriteFolderDeleteResponse(BaseModel):
    message: str
    folder_id: int
