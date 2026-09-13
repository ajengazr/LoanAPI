package com.ajeng.uts_loan.enums;

import org.springframework.core.convert.converter.Converter;
import org.springframework.core.convert.converter.ConverterFactory;

/**
 * Menyatukan cara enum diurai dari parameter kueri dengan cara Jackson
 * mengurainya dari badan permintaan.
 *
 * <p>Tanpa ini, {@code ?customerType=SUPER} ditangani konverter bawaan Spring
 * dan menghasilkan pesan umum, sementara nilai yang sama di badan JSON
 * menghasilkan pesan yang menyebutkan pilihan yang sah. Keduanya kini melewati
 * EnumParser, jadi klien menerima keterangan yang sama di mana pun kesalahannya.
 */
public class StringToEnumConverterFactory implements ConverterFactory<String, Enum<?>> {

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public <T extends Enum<?>> Converter<String, T> getConverter(Class<T> targetType) {
        return source -> (T) EnumParser.parse((Class) targetType, source, fieldName(targetType));
    }

    /** CustomerType menjadi customerType, agar pesannya cocok dengan nama parameter. */
    private static String fieldName(Class<?> targetType) {
        String simpleName = targetType.getSimpleName();
        return Character.toLowerCase(simpleName.charAt(0)) + simpleName.substring(1);
    }
}
