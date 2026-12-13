from sqlalchemy import Column, Integer, String, DateTime, Boolean, ForeignKey, UniqueConstraint, Float
from sqlalchemy.orm import relationship
from sqlalchemy.sql import func
from app.database import Base


class User(Base):
    __tablename__ = "users"

    id = Column(Integer, primary_key=True, index=True)
    email = Column(String(255), nullable=False, unique=True, index=True)
    password_hash = Column(String(255), nullable=False)
    created_at = Column(DateTime(timezone=True), server_default=func.now())
    last_login = Column(DateTime(timezone=True))
    temperature_target = Column(Float, nullable=True)
    temperature_enabled = Column(Boolean, nullable=True)
    preferences_updated_at = Column(DateTime(timezone=True), nullable=True)

    preferences = relationship("UserPreference", back_populates="user", cascade="all, delete-orphan")
    favorites = relationship("FavoriteCountry", back_populates="user", cascade="all, delete-orphan")
    favorite_folders = relationship("FavoriteFolder", back_populates="user", cascade="all, delete-orphan")


class UserPreference(Base):
    __tablename__ = "user_preferences"

    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(Integer, ForeignKey("users.id"), nullable=False)
    metric_type = Column(String(50), nullable=False)
    priority = Column(Integer, nullable=False)
    enabled = Column(Boolean, default=True, nullable=False)

    user = relationship("User", back_populates="preferences")

    __table_args__ = (
        UniqueConstraint('user_id', 'metric_type', name='uq_user_metric'),
    )


class FavoriteCountry(Base):
    __tablename__ = "favorite_countries"

    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(Integer, ForeignKey("users.id"), nullable=False)
    country_id = Column(Integer, ForeignKey("countries.id"), nullable=False)
    created_at = Column(DateTime(timezone=True), server_default=func.now())

    user = relationship("User", back_populates="favorites")
    country = relationship("Country", back_populates="favorites")

    __table_args__ = (
        UniqueConstraint('user_id', 'country_id', name='uq_user_country'),
    )


class FavoriteFolder(Base):
    __tablename__ = "favorite_folders"

    id = Column(Integer, primary_key=True, index=True)
    user_id = Column(Integer, ForeignKey("users.id", ondelete="CASCADE"), nullable=False)
    name = Column(String(20), nullable=False)
    created_at = Column(DateTime(timezone=True), server_default=func.now(), nullable=False)

    user = relationship("User", back_populates="favorite_folders")
    countries = relationship("FavoriteFolderCountry", back_populates="folder", cascade="all, delete-orphan")

    __table_args__ = (
        UniqueConstraint("user_id", "name", name="uq_user_favorite_folder_name"),
    )


class FavoriteFolderCountry(Base):
    __tablename__ = "favorite_folder_countries"

    folder_id = Column(
        Integer, ForeignKey("favorite_folders.id", ondelete="CASCADE"), primary_key=True
    )
    country_id = Column(
        Integer, ForeignKey("countries.id", ondelete="CASCADE"), primary_key=True
    )
    created_at = Column(DateTime(timezone=True), server_default=func.now(), nullable=False)

    folder = relationship("FavoriteFolder", back_populates="countries")
    country = relationship("Country")
