package com.example.demo;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;
import org.springframework.data.domain.Page;

import java.io.IOException;

public class PageSerializer extends StdSerializer<Page> {

    public PageSerializer() {
        super(Page.class);
    }

    @Override
    public void serialize(Page page, JsonGenerator gen, SerializerProvider provider) throws IOException {
        gen.writeStartObject();

        // Базовые поля обёртки
        gen.writeBooleanField("empty", page.isEmpty());
        gen.writeBooleanField("first", page.isFirst());
        gen.writeBooleanField("last", page.isLast());
        gen.writeNumberField("number", page.getNumber());
        gen.writeNumberField("size", page.getSize());
        gen.writeNumberField("totalElements", page.getTotalElements());
        gen.writeNumberField("totalPages", page.getTotalPages());
        gen.writeNumberField("numberOfElements", page.getNumberOfElements());

        // Поле sort — сериализуем как обычный объект
        if (page.getSort() != null) {
            gen.writeObjectField("sort", page.getSort());
        }

        // Содержимое с учётом активного @JsonView
        gen.writeFieldName("content");
        gen.writeStartArray();
        for (Object item : page.getContent()) {
            provider.defaultSerializeValue(item, gen);
        }
        gen.writeEndArray();

        gen.writeEndObject();
    }
}