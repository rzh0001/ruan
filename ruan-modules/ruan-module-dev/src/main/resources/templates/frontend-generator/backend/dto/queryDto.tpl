package #(dtoPackage);

#for(field : queryFields)
#if(field.javaType == "LocalDateTime" || field.javaType == "LocalDate")
import java.time.#(field.javaType);
#end
#end
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * #(tableComment)查询DTO
 *
 * @author #(author)
 * @since 1.0
 */
@Schema(description = "#(tableComment)查询DTO")
public record #(className)QueryDto(
#for(field : queryFields)
    
    @Schema(description = "#(field.fieldLabel)")
    #(field.javaType) #(field.javaFieldName),
#end
    
    /* 分页参数 */
    @Schema(description = "页码")
    Integer pageNum,
    
    @Schema(description = "每页大小")
    Integer pageSize
) {
}
