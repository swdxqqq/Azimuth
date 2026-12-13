package com.example.azimuth_mobile.testutil

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

fun httpError(code: Int): HttpException =
    HttpException(Response.error<Unit>(code, "".toResponseBody("application/json".toMediaType())))
