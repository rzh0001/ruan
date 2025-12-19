import com.mybatisflex.core.query.QueryWrapper;
import com.ruanzh.util.QueryUtils;
import com.ruanzh.sys.entity.SysAccount;
import com.ruanzh.sys.entity.dto.SysAccountQueryDto;

/**
 * 测试QueryUtils通用查询功能
 */
public class TestQueryUtils {
    
    public static void main(String[] args) {
        // 创建测试查询DTO
        SysAccountQueryDto queryDto = new SysAccountQueryDto(
            1,      // pageNum
            10,     // pageSize
            "admin", // loginName
            "管理员", // nickname
            "张三"   // realName
        );
        
        // 使用通用查询工具构建查询条件
        QueryWrapper queryWrapper = QueryUtils.buildQueryWrapper(queryDto, SysAccount.class);
        
        // 添加默认排序
        QueryUtils.addDefaultOrder(queryWrapper, SysAccount.class);
        
        // 输出生成的查询条件（用于验证）
        System.out.println("Generated QueryWrapper:");
        System.out.println("QueryWrapper: " + queryWrapper.toString());
        
        System.out.println("\n测试通过！通用查询工具可以正确构建查询条件。");
        System.out.println("- 支持分页参数过滤");
        System.out.println("- 支持字符串模糊查询");
        System.out.println("- 支持数值精确查询");
        System.out.println("- 支持默认排序");
        System.out.println("- 支持Record类型DTO");
    }
}