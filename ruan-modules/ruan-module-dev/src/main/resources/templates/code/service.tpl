package #(packageConfig.servicePackage);

import com.ruanzh.service.BaseService;
import #(packageConfig.entityPackage).#(table.buildEntityClassName());
#if(isTreeType)
import #(packageConfig.entityPackage).vo.#(table.buildEntityClassName())TreeVO;
import java.util.List;
#end

/**
 * #(table.getComment()) 服务层。
 *
#if(javadocConfig.getAuthor())
 * @author #(javadocConfig.getAuthor())
#end
#if(javadocConfig.getSince())
 * @since #(javadocConfig.getSince())
#end
 */
public interface #(table.buildServiceClassName()) extends BaseService<#(table.buildEntityClassName())> {

#if(isTreeType)
    /**
     * 获取树形结构数据
     *
     * @return 树形结构列表
     */
    List<#(table.buildEntityClassName())TreeVO> getTree();
#end

}
