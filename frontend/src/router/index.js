import Vue from 'vue';
import VueRouter from 'vue-router';
import PublicLayout from '../layouts/PublicLayout.vue';
import Home from '../views/public/Home.vue';
import { setSessionExpiredHandler } from '../api/request';
import { checkManageAccess, protectedHome } from './authGuard';
import { legacyAdminRoute } from '../utils/adminNavigation';
const Search = () => import(/* webpackChunkName: "public-pages" */ '../views/public/Search.vue');
const Notices = () => import(/* webpackChunkName: "public-pages" */ '../views/public/Notices.vue');
const AppShell = () => import(/* webpackChunkName: "manage-pages" */ '../components/AppShell.vue');
const AdminNotices = () => import(/* webpackChunkName: "manage-pages" */ '../views/AdminNotices.vue');
const AdminProductCategories = () => import(/* webpackChunkName: "manage-pages" */ '../views/AdminProductCategories.vue');
const AdminArchives = () => import(/* webpackChunkName: "manage-pages" */ '../views/AdminArchives.vue');
const Dashboard = () => import(/* webpackChunkName: "manage-pages" */ '../views/Dashboard.vue');
const Bases = () => import(/* webpackChunkName: "manage-pages" */ '../views/Bases.vue');
const Login = () => import('../views/public/Login.vue');
const FarmerReview = () => import(
    /* webpackChunkName: "manage-pages" */
    '../views/FarmerReview.vue'
    );
const FarmerApply = () => import(
    /* webpackChunkName: "public-pages" */
    '../views/public/FarmerApply.vue'
    );
const FarmerWorkspace = () => import(
    /* webpackChunkName: "farmer-pages" */
    '../views/FarmerWorkspace.vue'
    );
const FarmerBases = () => import(
    /* webpackChunkName: "farmer-pages" */
    '../views/FarmerBases.vue'
    );
const FarmerProducts = () => import(
    /* webpackChunkName: "farmer-pages" */
    '../views/FarmerProducts.vue'
    );
const FarmerBatches = () => import(
    /* webpackChunkName: "farmer-pages" */
    '../views/FarmerBatches.vue'
    );
const AdminBatchReview = () => import(
    /* webpackChunkName: "manage-pages" */
    '../views/AdminBatchReview.vue'
    );
const AdminLogistics = () => import(
    /* webpackChunkName: "manage-pages" */
    '../views/AdminLogistics.vue'
    );
const FarmerScan = () => import(
    /* webpackChunkName: "farmer-pages" */
    '../views/FarmerScan.vue'
    );
const FarmerRecords = () => import(
    /* webpackChunkName: "farmer-pages" */
    '../views/FarmerRecords.vue'
    );

Vue.use(VueRouter);

const router = new VueRouter({
    mode:'history',
    routes:[
        {
            path: '/farmer',
            name: 'FarmerWorkspace',
            component: FarmerWorkspace
        },
        {
            path: '/farmer/bases',
            name: 'FarmerBases',
            component: FarmerBases
        },
        {
            path: '/farmer/products',
            name: 'FarmerProducts',
            component: FarmerProducts
        },
        {
            path: '/farmer/batches',
            name: 'FarmerBatches',
            component: FarmerBatches
        },
        {
            path: '/farmer/scan',
            name: 'FarmerScan',
            component: FarmerScan
        },
        {
            path: '/farmer/batches/:batchId/records',
            name: 'FarmerRecords',
            component: FarmerRecords
        },
        {path:'/',component:PublicLayout,children:[
                {path:'',name:'public-home',component:Home},
                {path:'search',name:'public-search',component:Search},
                {path:'notices',name:'notices',component:Notices},
                {path:'notices/:id',name:'notice-detail',component:Notices},
                {path:'farmer-apply',name:'farmer-apply',component:FarmerApply},
                {path:'login',name:'login',component:Login}
            ]},
        {path:'/manage',component:AppShell,children:[
                {path:'',name:'dashboard',component:Dashboard},
                {path:'bases',name:'bases',component:Bases},
                {path:'logistics',name:'AdminLogistics',component:AdminLogistics},
                {path:'product-categories',name:'AdminProductCategories',component:AdminProductCategories},
                {path:'products',name:'AdminProductArchives',component:AdminArchives,props:{mode:'products'}},
                {path:'batches',name:'AdminBatchArchives',component:AdminArchives,props:{mode:'batches'}},
                {path:'records',name:'AdminProductionRecords',component:AdminArchives,props:{mode:'records'}},
                {path:'notices',name:'AdminNotices',component:AdminNotices},
                {path:'module/:section',redirect: to => legacyAdminRoute(to.params.section)},
                {
                    path: 'farmer-applications',
                    name: 'FarmerApplications',
                    component: FarmerReview
                },
                {
                    path: 'batch-reviews',
                    name: 'AdminBatchReviews',
                    component: AdminBatchReview
                },
            ]},
        {path:'/bases',redirect:'/manage/bases'},
        {path:'/trace',redirect:'/search'},
        {path:'*',redirect:'/'}
    ],
    scrollBehavior(){return{x:0,y:0};}
});

// 后端身份与角色校验是管理入口的权限依据。
router.beforeEach(checkManageAccess);
let redirecting = false;
setSessionExpiredHandler(() => {
    const route = router.currentRoute;
    if (redirecting || !protectedHome(route.path)) return;
    redirecting = true;
    router.replace({ path: '/login', query: { redirect: route.fullPath, reason: 'session' } })
        .catch(() => {}).finally(() => { redirecting = false; });
});

export default router;
