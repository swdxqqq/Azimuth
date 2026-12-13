package com.example.azimuth_mobile.domain.model

/**
 * Страница результатов с общим количеством элементов.
 *
 * @param T Тип элемента страницы.
 * @property items Элементы текущей страницы.
 * @property total Общее количество элементов.
 * @property page Номер текущей страницы (начиная с 1).
 */
data class PagedResult<T>(
    val items: List<T>,
    val total: Int,
    val page: Int
)
