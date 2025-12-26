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

import #(packageConfig.entityPackage).dto.#(entityClassName)CreateDto;
import #(packageConfig.entityPackage).dto.#(entityClassName)UpdateDto;
import #(packageConfig.entityPackage).dto.#(entityClassName)QueryDto;
#if(isTreeType)
import #(packageConfig.entityPackage).vo.#(entityClassName)TreeVO;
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
    public Result<#(entityClassName)> create(#if(enableValidate)@Valid #end@RequestBody #if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("#(tableComment)创建参数") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "#(tableComment)创建参数")#end #(entityClassName)CreateDto createDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        #(entityClassName) #(entityVarName) = createDto.toEntity();
        
        // 使用BaseService的createEntity方法
        #(entityClassName) result = #(serviceVarName).createEntity(#(entityVarName));
        return Result.success(result);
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
        boolean success = #(serviceVarName).deleteEntity(id);
        return Result.success(success);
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
        boolean success = #(serviceVarName).batchDeleteEntity(ids);
        return Result.success(success);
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
    public Result<#(entityClassName)> update(#if(enableValidate)@Valid #end@RequestBody #if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("#(tableComment)更新参数") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "#(tableComment)更新参数")#end #(entityClassName)UpdateDto updateDto) {
        // DTO转换在Controller层处理 - 使用Record的toEntity方法
        #(entityClassName) existing#(entityClassName) = #(serviceVarName).getById(updateDto.id());
        if (existing#(entityClassName) == null) {
            return Result.error("#(tableComment)不存在");
        }
        
        #(entityClassName) #(entityVarName) = updateDto.toEntity(existing#(entityClassName));
        
        // 使用BaseService的updateEntity方法
        #(entityClassName) result = #(serviceVarName).updateEntity(#(entityVarName));
        return Result.success(result);
    }

    /**
     * 分页查询#(tableComment)列表
     *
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
    public Result<Page<#(entityClassName)>> page(#if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("查询参数") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "查询参数") #end #(entityClassName)QueryDto queryDto) {
        Page<#(entityClassName)> page = new Page<>(queryDto.pageNum(), queryDto.pageSize());
        Page<#(entityClassName)> result = #(serviceVarName).pageWithQuery(page, queryDto);
        return Result.success(result);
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
        #(entityClassName) #(entityVarName) = #(serviceVarName).getEntityById(id);
        return Result.success(#(entityVarName));
    }

    /**
     * 获取#(tableComment)列表（不分页）
     *
     * @param queryDto 查询参数
     * @return #(tableComment)列表
     */
    @GetMapping("/list")
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiOperation("获取#(tableComment)列表")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Operation(summary = "获取#(tableComment)列表")
    #end
    public Result<List<#(entityClassName)>> list(#if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("查询参数") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "查询参数") #end #(entityClassName)QueryDto queryDto) {
        List<#(entityClassName)> list = #(serviceVarName).listWithQuery(queryDto);
        return Result.success(list);
    }

    /**
     * 导出#(tableComment)数据
     *
     * @param queryDto 查询参数
     * @return 导出的数据列表
     */
    @GetMapping("/export")
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiOperation("导出#(tableComment)数据")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Operation(summary = "导出#(tableComment)数据")
    #end
    public Result<List<#(entityClassName)>> export(#if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("查询参数") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "查询参数") #end #(entityClassName)QueryDto queryDto) {
        List<#(entityClassName)> data = #(serviceVarName).exportData(queryDto);
        return Result.success(data);
    }

    /**
     * 统计#(tableComment)数量
     *
     * @param queryDto 查询参数
     * @return 统计数量
     */
    @GetMapping("/count")
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiOperation("统计#(tableComment)数量")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Operation(summary = "统计#(tableComment)数量")
    #end
    public Result<Long> count(#if(withSwagger && swaggerVersion.getName() == "FOX")@ApiParam("查询参数") #end #if(withSwagger && swaggerVersion.getName() == "DOC")@Parameter(description = "查询参数") #end #(entityClassName)QueryDto queryDto) {
        long count = #(serviceVarName).countWithQuery(queryDto);
        return Result.success(count);
    }

#if(isTreeType)
    /**
     * 获取#(tableComment)树形结构
     *
     * @return #(tableComment)树形结构
     */
    @GetMapping("/tree")
    #if(withSwagger && swaggerVersion.getName() == "FOX")
    @ApiOperation("获取#(tableComment)树形结构")
    #end
    #if(withSwagger && swaggerVersion.getName() == "DOC")
    @Operation(summary = "获取#(tableComment)树形结构")
    #end
    public Result<List<#(entityClassName)TreeVO>> getTree() {
        List<#(entityClassName)TreeVO> tree = #(serviceVarName).getTree();
        return Result.success(tree);
    }
#end

}
