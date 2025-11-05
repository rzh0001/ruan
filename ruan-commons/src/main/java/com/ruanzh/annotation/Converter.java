package com.ruanzh.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
//@Mapper
public @interface Converter {
//    @AliasFor(annotation = Mapper.class)
//    String componentModel() default "spring";
}
