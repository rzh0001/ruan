package #(dtoPackage);

#for(field : formFields)
#if(field.javaType == "LocalDateTime" || field.javaType == "LocalDate")
import java.time.#(field.javaType);
#end
#end
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;
import #(entityPackageName).#(entityClassName);

/**
 * #(tableComment)创建DTO
 *
 * @author #(author)
 * @since 1.0
 */
@Schema(description = "#(tableComment)创建DTO")
public record #(className)CreateDto(
#for(field : formFields)
    
    #if(field.isRequired == 1)
    #if(field.javaType == "String")
    @NotBlank(message = "#(field.fieldLabel)不能为空")
    #else
    @NotNull(message = "#(field.fieldLabel)不能为空")
    #end
    #end
    #if(field.javaType == "String" && field.maxLength != null)
    @Size(max = #(field.maxLength), message = "#(field.fieldLabel)长度不能超过#(field.maxLength)个字符")
    #end
    #if(field.javaType == "String" && field.minLength != null)
    @Size(min = #(field.minLength), message = "#(field.fieldLabel)长度不能少于#(field.minLength)个字符")
    #end
    #if(field.formType == "email")
    @Email(message = "邮箱格式不正确")
    #end
    #if(field.regexPattern != null && field.regexPattern != "")
    @Pattern(regexp = "#(field.regexPattern)", message = "#(field.validationMessage ?? field.fieldLabel + '格式不正确')")
    #end
    @Schema(description = "#(field.fieldLabel)")
    #(field.javaType) #(field.javaFieldName)#if(for.index < for.size - 1),#end
#end
) {
    
    /**
     * 转换为实体对象
     * 
     * @return #(entityClassName)实体
     */
    public #(entityClassName) toEntity() {
        #(entityClassName) entity = new #(entityClassName)();
#for(field : formFields)
        entity.set#(firstCharToUpperCase(field.javaFieldName))(this.#(field.javaFieldName)());
#end
        return entity;
    }
}
