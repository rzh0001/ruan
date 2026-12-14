-- 修复字典数据菜单路由：旧路径 /system/sysDictData 没有对应页面，
-- 实际页面为 /system/sysDict/data（src/app/(dashboard)/system/sysDict/data/page.tsx）。
UPDATE sys_menu
SET path = '/system/sysDict/data',
    component = '/system/sysDict/data/page'
WHERE menu_code = 'system:dict-data'
   OR path = '/system/sysDictData';
