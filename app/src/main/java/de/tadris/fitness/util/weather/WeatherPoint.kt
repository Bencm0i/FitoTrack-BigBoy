package de.tadris.fitness.util.weather

class WeatherPoint {
    private val temperature: Double?
    private val pressure: Double?
    private val humidity: Double?
    private val windSpeed: Double?
    private val windDirectionDegrees: Double?
    private val cloudiness: Double?
    private val status: String?

    constructor(temperature: Double, pressure: Double, humidity: Double, windSpeed: Double, windDirectionDegrees: Double, cloudiness: Int, status: String) {
        this.temperature = temperature
        this.pressure = pressure
        this.humidity = humidity
        this.windSpeed = windSpeed
        this.windDirectionDegrees = windDirectionDegrees
        this.cloudiness = cloudiness
        this.status = status
    }
}