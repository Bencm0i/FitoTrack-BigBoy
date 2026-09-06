package de.tadris.fitness.util.export.gpx.model;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.ContextualSerializer;

import androidx.annotation.Keep;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class DecimalPlacesSerializer
        extends JsonSerializer<Double>
        implements ContextualSerializer {

    private final int decimalPlaces;

    /**
     * No-arg constructor required by Jackson for initial instantiation
     * via reflection before {@link #createContextual} is called.
     */
    @Keep
    @SuppressWarnings("unused")
    public DecimalPlacesSerializer() {
        this(0); // Default placeholder
    }

    public DecimalPlacesSerializer(int decimalPlaces) {
        this.decimalPlaces = decimalPlaces;
    }

    @Override
    public void serialize(
            Double value,
            JsonGenerator generator,
            SerializerProvider serializers
    ) throws IOException {
        if (value == null) {
            generator.writeNull();
            return;
        }

        BigDecimal rounded = BigDecimal.valueOf(value)
                .setScale(decimalPlaces, RoundingMode.HALF_UP);

        generator.writeNumber(rounded);
    }

    @Override
    public JsonSerializer<?> createContextual(
            SerializerProvider provider,
            BeanProperty property
    ) {
        if (property != null) {
            DecimalPlaces annotation =
                    property.getAnnotation(DecimalPlaces.class);

            if (annotation != null) {
                return new DecimalPlacesSerializer(annotation.value());
            }
        }

        return this;
    }
}
