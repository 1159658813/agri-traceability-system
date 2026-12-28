export const ADMIN_GROUPS = [
    { title: '工作空间', items: [
            { name: 'dashboard', title: '概览工作台', path: '/manage', icon: 'el-icon-menu' }
        ] },
    { title: '审核管理', items: [
            { name: 'FarmerApplications', title: '农户入驻审核', path: '/manage/farmer-applications', icon: 'el-icon-user' },
            { name: 'AdminBatchReviews', title: '批次审核与评分', path: '/manage/batch-reviews', icon: 'el-icon-circle-check' }
        ] },
    { title: '溯源业务监管', items: [
            { name: 'bases', title: '种植基地', path: '/manage/bases', icon: 'el-icon-map-location' },
            { name: 'AdminProductCategories', title: '农产品分类', path: '/manage/product-categories', icon: 'el-icon-s-grid' },
            { name: 'AdminProductArchives', title: '农产品档案', path: '/manage/products', icon: 'el-icon-collection' },
            { name: 'AdminBatchArchives', title: '溯源批次', path: '/manage/batches', icon: 'el-icon-tickets' },
            { name: 'AdminProductionRecords', title: '生产与流通记录', path: '/manage/records', icon: 'el-icon-notebook-2' },
            { name: 'AdminLogistics', title: '物流监管', path: '/manage/logistics', icon: 'el-icon-truck' }
        ] },
    { title: '平台运营', items: [
            { name: 'AdminNotices', title: '公告管理', path: '/manage/notices', icon: 'el-icon-bell' }
        ] }
];

export function adminTitle(routeName) {
    const item = ADMIN_GROUPS.flatMap(group => group.items).find(x => x.name === routeName);
    return item ? item.title : '工作空间';
}

export function legacyAdminRoute(section) {
    const direct = { products: '/manage/products', batches: '/manage/batches',
        logistics: '/manage/logistics', completeness: '/manage/batch-reviews', notices: '/manage/notices' };
    const records = { farm: 'FARM', harvest: 'HARVEST', quality: 'QUALITY', circulation: 'CIRCULATION' };
    if (Object.prototype.hasOwnProperty.call(direct, section)) return direct[section];
    if (Object.prototype.hasOwnProperty.call(records, section)) return { path: '/manage/records', query: { kind: records[section] } };
    return '/manage';
}
