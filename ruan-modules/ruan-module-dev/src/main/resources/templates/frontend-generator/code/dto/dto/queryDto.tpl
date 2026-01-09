package #(dtoPackage);

#for(field : queryFields)
#if(field.javaType == "LocalDateTime" || field.javaType == "LocalDate")
import java.time.#(field.javaType);
#end
#end
import io.swagger.v3.oas.annotations.media.Schema;
import com.ruanzh.web.domain.PageQuery;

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
    #(field.javaType) #(field.javaFieldName)#if(for.index < for.size - 1),#end
#end
) implements PageQuery {
}