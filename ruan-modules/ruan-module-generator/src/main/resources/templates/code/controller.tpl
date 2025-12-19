#set(tableComment = table.getComment())
#set(primaryKeyType = table.getPrimaryKey().getPropertySimpleType())
#set(entityClassName = table.buildEntityClassName())
#set(entityVarName = firstCharToLowerCase(entityClassName))
#set(serviceVarName = firstCharToLowerCase(table.buildServiceClassName()))
package #(packageConfig.controllerPackage);

import com.mybatisflex.core.paginate.Page;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import #(packageConfig.entityPackage).#(entityClassName);
import #(packageConfig.servicePackage).#(table.buildServiceClassName());
import org.springframework.beans.BeanUtils;

#if(controllerConfig.superClass != null)
import #(controllerConfig.buildSuperClassImport());
#end
#if(withSwagger && swaggerVersion.getName() == "FOX")
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
#end
#if(withSwagger && swaggerVersion.getName() == "DOC")
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
#end
import java.util.List;

import #(packageConfig.entityPackage).dto.#(entityClassName)CreateDto;
import #(packageConfig.entityPackage).dto.#(entityClassName)UpdateDto;
import #(packageConfig.entityPackage).dto.#(entityClassName)QueryDto;
#if(enableValidate)
import jakarta.validation.Valid;
#end

/**
 * #(tableComment)管理控制层
 *
#if(javadocConfig.getAuthor())
 * @author #(javadocConfig.getAuthor())
#end
#if(javadocConfig.getSince())
 * @since #(javadocConfig.getSince())
#end
 */
#if(controllerConfig.restStyle)
@RestController
#else
@Controller
#end
#if(withSwagger && swaggerVersion.getName() == "FOX")
@Api("#(tableComment)管理接口")
#end
#if(withSwagger && swaggerVersion.getName() == "DOC")
@Tag(name = "#(tableComment)管理接口")
#end
@RequestMapping("#(table.buildControllerRequestMappingPrefix())/#(firstCharToLowerCase(entityClassName))")
@RequiredArgsConstructor
public class #(table.buildControllerClassName()) #if(controllerConfig.superClass)extends #(controllerConfig.buildSuperClassName()) #end {

    private final #(table.buildServiceClassName()) #(serviceVarName);

    /**
     * 创建#(tableComment)
     *
     * @param createDto #(tableComment)创建参数
     * @return 创建的#(tableComment)
     */
    @PostMapping
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiOperation("创建#(tableComment)")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Operation(summary = "创建#(tableComment)")
    #end
    public #(entityClassName) create(#if(enableValidate)@Valid #end@RequestBody #if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("#(tableComment)创建参数") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "#(tableComment)创建参数")#end #(entityClassName)CreateDto createDto) {
        #(entityClassName) #(entityVarName) = new #(entityClassName)();
        BeanUtils.copyProperties(createDto, #(entityVarName));
        #(serviceVarName).save(#(entityVarName));
        return #(entityVarName);
    }

    /**
     * 删除#(tableComment)
     *
     * @param id #(tableComment)ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiOperation("删除#(tableComment)")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Operation(summary = "删除#(tableComment)")
    #end
    public boolean remove(@PathVariable #if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("#(tableComment)ID") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "#(tableComment)ID") #end #(primaryKeyType) id) {
        return #(serviceVarName).removeById(id);
    }

    /**
     * 批量删除#(tableComment)
     *
     * @param ids #(tableComment)ID列表
     * @return 删除结果
     */
    @DeleteMapping("/batch")
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiOperation("批量删除#(tableComment)")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Operation(summary = "批量删除#(tableComment)")
    #end
    public boolean removeBatch(@RequestBody #if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("#(tableComment)ID列表") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "#(tableComment)ID列表") #end List<#(primaryKeyType)> ids) {
        return #(serviceVarName).removeByIds(ids);
    }

    /**
     * 更新#(tableComment)信息
     *
     * @param updateDto #(tableComment)更新参数
     * @return 更新后的#(tableComment)
     */
    @PutMapping
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiOperation("更新#(tableComment)信息")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Operation(summary = "更新#(tableComment)信息")
    #end
    public #(entityClassName) update(#if(enableValidate)@Valid #end@RequestBody #if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("#(tableComment)更新参数") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "#(tableComment)更新参数")#end #(entityClassName)UpdateDto updateDto) {
        #(entityClassName) #(entityVarName) = #(serviceVarName).getById(updateDto.id());
        BeanUtils.copyProperties(updateDto, #(entityVarName));
        // 确保版本号正确设置（乐观锁必需）
        #(entityVarName).setVersion(updateDto.version());
        #(serviceVarName).updateById(#(entityVarName));
        return #(entityVarName);
    }

    /**
     * 分页查询#(tableComment)列表
     *
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiOperation("分页查询#(tableComment)列表")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Operation(summary = "分页查询#(tableComment)列表")
    #end
    public Page<#(entityClassName)> page(#if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("查询参数") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "查询参数") #end #(entityClassName)QueryDto queryDto) {
        Page<#(entityClassName)> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        return #(serviceVarName).pageWithQuery(page, queryDto);
    }

    /**
     * 根据ID获取#(tableComment)详情
     *
     * @param id #(tableComment)ID
     * @return #(tableComment)详情
     */
    @GetMapping("/{id}")
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiOperation("根据ID获取#(tableComment)详情")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Operation(summary = "根据ID获取#(tableComment)详情")
    #end
    public #(entityClassName) getInfo(@PathVariable #if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("#(tableComment)ID") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "#(tableComment)ID") #end #(primaryKeyType) id) {
        return #(serviceVarName).getById(id);
    }

}
