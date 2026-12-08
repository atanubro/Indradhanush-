package com.example.data.remote

import com.squareup.moshi.Json
import retrofit2.http.GET
import retrofit2.http.Query

data class OpenWeatherResponse(
    @Json(name = "name") val name: String = "",
    @Json(name = "weather") val weather: List<WeatherConditionDto> = emptyList(),
    @Json(name = "main") val main: WeatherMainDto? = null,
    @Json(name = "wind") val wind: WeatherWindDto? = null,
    @Json(name = "sys") val sys: WeatherSysDto? = null,
    @Json(name = "dt") val dt: Long = 0L
)

data class WeatherConditionDto(
    @Json(name = "id") val id: Int = 800,
    @Json(name = "main") val main: String = "",
    @Json(name = "description") val description: String = "",
    @Json(name = "icon") val icon: String = ""
)

data class WeatherMainDto(
    @Json(name = "temp") val temp: Double = 0.0,
    @Json(name = "feels_like") val feelsLike: Double = 0.0,
    @Json(name = "temp_min") val tempMin: Double = 0.0,
    @Json(name = "temp_max") val tempMax: Double = 0.0,
    @Json(name = "humidity") val humidity: Int = 0
)

data class WeatherWindDto(
    @Json(name = "speed") val speed: Double = 0.0
)

data class WeatherSysDto(
    @Json(name = "country") val country: String = ""
)

interface OpenWeatherApiService {
    @GET("data/2.5/weather")
    suspend fun getCurrentWeather(
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
        @Query("units") units: String,
        @Query("appid") apiKey: String
    ): OpenWeatherResponse

    companion object {
        const val BASE_URL = "https://api.openweathermap.org/"
    }
}
