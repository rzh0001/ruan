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
import com.ruanzh.web.domain.Result;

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

#if(enableDto)
import org.springframework.beans.BeanUtils;
import #(packageConfig.basePackage).entity.dto.#(entityClassName)CreateDto;
import #(packageConfig.basePackage).entity.dto.#(entityClassName)UpdateDto;
import #(packageConfig.basePackage).entity.dto.#(entityClassName)QueryDto;
#end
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
#if(enableDto)
     * @param createDto #(tableComment)创建参数
#else
     * @param #(entityVarName) #(tableComment)信息
#end
     * @return 创建结果
     */
    @PostMapping
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiOperation("创建#(tableComment)")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Operation(summary = "创建#(tableComment)")
    #end
    public Result<Boolean> add(#if(enableValidate)@Valid #end@RequestBody #if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("#(tableComment)创建参数") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "#(tableComment)创建参数")#end #if(enableDto) #(entityClassName)CreateDto createDto#else #(entityClassName) #(entityVarName)#end) {
#if(enableDto)
        #(entityClassName) #(entityVarName) = new #(entityClassName)();
        BeanUtils.copyProperties(createDto, #(entityVarName));
        boolean success = #(serviceVarName).save(#(entityVarName));
        return success ? Result.success(true) : Result.error("创建失败");
#else
        boolean success = #(serviceVarName).save(#(entityVarName));
        return success ? Result.success(true) : Result.error("创建失败");
#end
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
    public Result<Boolean> remove(@PathVariable #if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("#(tableComment)ID") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "#(tableComment)ID") #end #(primaryKeyType) id) {
        boolean success = #(serviceVarName).removeById(id);
        return success ? Result.success(true) : Result.error("删除失败");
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
    public Result<Boolean> removeBatch(@RequestBody #if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("#(tableComment)ID列表") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "#(tableComment)ID列表") #end List<#(primaryKeyType)> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("请选择要删除的数据");
        }
        boolean success = #(serviceVarName).removeByIds(ids);
        return success ? Result.success(true) : Result.error("批量删除失败");
    }

    /**
     * 更新#(tableComment)信息
     *
#if(enableDto)
     * @param updateDto #(tableComment)更新参数
#else
     * @param #(entityVarName) #(tableComment)信息
#end
     * @return 更新结果
     */
    @PutMapping
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiOperation("更新#(tableComment)信息")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Operation(summary = "更新#(tableComment)信息")
    #end
    public Result<Boolean> update(#if(enableValidate)@Valid #end@RequestBody #if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("#(tableComment)更新参数") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "#(tableComment)更新参数")#end #if(enableDto) #(entityClassName)UpdateDto updateDto#else #(entityClassName) #(entityVarName)#end) {

#if(enableDto)
        #(entityClassName) #(entityVarName) = new #(entityClassName)();
        BeanUtils.copyProperties(updateDto, #(entityVarName));
        boolean success = #(serviceVarName).updateById(#(entityVarName));
        return success ? Result.success(true) : Result.error("更新失败");
#else
        boolean success = #(serviceVarName).updateById(#(entityVarName));
        return success ? Result.success(true) : Result.error("更新失败");
#end
    }

    /**
     * 获取#(tableComment)列表
     *
     * @param queryDto 查询参数
     * @return #(tableComment)列表
     */
    @GetMapping
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiOperation("获取#(tableComment)列表")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Operation(summary = "获取#(tableComment)列表")
    #end
    public Result<List<#(entityClassName)>> list(#if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("查询参数") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "查询参数") #end #(entityClassName)QueryDto queryDto) {
        List<#(entityClassName)> list = #(serviceVarName).list();
        return Result.success(list);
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
    public Result<#(entityClassName)> getInfo(@PathVariable #if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("#(tableComment)ID") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "#(tableComment)ID") #end #(primaryKeyType) id) {
        #(entityClassName) entity = #(serviceVarName).getById(id);
        return entity != null ? Result.success(entity) : Result.error("数据不存在");
    }

    /**
     * 分页查询#(tableComment)列表
     *
     * @param page 分页对象
     * @param queryDto 查询参数
     * @return 分页结果
     */
    @GetMapping("/page")
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiOperation("分页查询#(tableComment)列表")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Operation(summary = "分页查询#(tableComment)列表")
    #end
    public Result<Page<#(entityClassName)>> page(#if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("分页信息") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "分页信息") #end Page<#(entityClassName)> page, #if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("查询参数") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "查询参数") #end #(entityClassName)QueryDto queryDto) {
        Page<#(entityClassName)> pageResult = #(serviceVarName).page(page);
        return Result.success(pageResult);
    }

}
