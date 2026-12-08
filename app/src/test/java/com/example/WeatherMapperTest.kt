package com.example

import com.example.data.remote.OpenWeatherResponse
import com.example.data.remote.WeatherConditionDto
import com.example.data.remote.WeatherMainDto
import com.example.data.remote.WeatherSysDto
import com.example.data.remote.WeatherWindDto
import com.example.domain.model.WeatherConditionCategory
import com.example.domain.model.WeatherMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherMapperTest {

    @Test
    fun isValidApiKey_rejectsBlankAndPlaceholderValues() {
        assertFalse(WeatherMapper.isValidApiKey(null))
        assertFalse(WeatherMapper.isValidApiKey(""))
        assertFalse(WeatherMapper.isValidApiKey("   "))
        assertFalse(WeatherMapper.isValidApiKey("MY_OPENWEATHER_API_KEY"))
        assertFalse(WeatherMapper.isValidApiKey("YOUR_OPENWEATHERMAP_API_KEY"))
        assertFalse(WeatherMapper.isValidApiKey("null"))
        assertTrue(WeatherMapper.isValidApiKey("a1b2c3d4e5f67890"))
    }

    @Test
    fun classifyCondition_mapsOpenWeatherIdsAndDayNightIconsAccurately() {
        assertEquals(WeatherConditionCategory.THUNDERSTORM, WeatherMapper.classifyCondition(211, "11d"))
        assertEquals(WeatherConditionCategory.DRIZZLE, WeatherMapper.classifyCondition(301, "09d"))
        assertEquals(WeatherConditionCategory.RAIN, WeatherMapper.classifyCondition(502, "10d"))
        assertEquals(WeatherConditionCategory.SNOW, WeatherMapper.classifyCondition(601, "13d"))
        assertEquals(WeatherConditionCategory.ATMOSPHERE, WeatherMapper.classifyCondition(741, "50d"))
        assertEquals(WeatherConditionCategory.CLEAR_DAY, WeatherMapper.classifyCondition(800, "01d"))
        assertEquals(WeatherConditionCategory.CLEAR_NIGHT, WeatherMapper.classifyCondition(800, "01n"))
        assertEquals(WeatherConditionCategory.PARTLY_CLOUDY, WeatherMapper.classifyCondition(802, "03d"))
        assertEquals(WeatherConditionCategory.CLOUDY, WeatherMapper.classifyCondition(804, "04d"))
    }

    @Test
    fun toSnapshot_formatsFieldsAndUnitsFromOpenWeatherResponse() {
        val response = OpenWeatherResponse(
            name = "Bengaluru",
            weather = listOf(
                WeatherConditionDto(
                    id = 801,
                    main = "Clouds",
                    description = "few clouds",
                    icon = "02d"
                )
            ),
            main = WeatherMainDto(
                temp = 26.4,
                feelsLike = 27.2,
                tempMin = 21.6,
                tempMax = 29.8,
                humidity = 58
            ),
            wind = WeatherWindDto(speed = 3.5),
            sys = WeatherSysDto(country = "IN")
        )

        val snapshot = WeatherMapper.toSnapshot(
            response = response,
            useFahrenheit = false,
            fetchedAtMillis = 123456L
        )

        assertEquals("Bengaluru, IN", snapshot.locationLabel)
        assertEquals("26°", snapshot.formattedTemperature)
        assertEquals("H:30°  L:22°", snapshot.formattedHighLow)
        assertEquals("Feels 27°", snapshot.formattedFeelsLike)
        assertEquals("Few clouds", snapshot.conditionDescription)
        assertEquals(WeatherConditionCategory.PARTLY_CLOUDY, snapshot.conditionCategory)
        assertEquals("°C", snapshot.unitSymbol)
        assertEquals(58, snapshot.humidity)
        assertFalse(snapshot.isNight)
    }
}
