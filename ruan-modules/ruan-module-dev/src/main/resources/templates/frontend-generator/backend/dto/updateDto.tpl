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
 * #(tableComment)更新DTO
 *
 * @author #(author)
 * @since 1.0
 */
@Schema(description = "#(tableComment)更新DTO")
public record #(className)UpdateDto(
    
    @NotNull(message = "ID不能为空")
    @Schema(description = "主键ID")
    Long id,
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
     * @param existingEntity 现有实体（用于保留不更新的字段）
     * @return #(entityClassName)实体
     */
    public #(entityClassName) toEntity(#(entityClassName) existingEntity) {
        existingEntity.setId(this.id());
#for(field : formFields)
        existingEntity.set#(firstCharToUpperCase(field.javaFieldName))(this.#(field.javaFieldName)());
#end
        return existingEntity;
    }
}
