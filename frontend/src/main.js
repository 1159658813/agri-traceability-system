import Vue from 'vue';
import Button from 'element-ui/lib/button';
import Input from 'element-ui/lib/input';
import Table from 'element-ui/lib/table';
import TableColumn from 'element-ui/lib/table-column';
import Pagination from 'element-ui/lib/pagination';
import Drawer from 'element-ui/lib/drawer';
import Loading from 'element-ui/lib/loading';
import Select from 'element-ui/lib/select';
import Option from 'element-ui/lib/option';
import InputNumber from 'element-ui/lib/input-number';
import Tag from 'element-ui/lib/tag';
import Alert from 'element-ui/lib/alert';
import Dialog from 'element-ui/lib/dialog';
import Tabs from 'element-ui/lib/tabs';
import TabPane from 'element-ui/lib/tab-pane';
import RadioGroup from 'element-ui/lib/radio-group';
import RadioButton from 'element-ui/lib/radio-button';

import 'element-ui/lib/theme-chalk/base.css';
import 'element-ui/lib/theme-chalk/icon.css';
import 'element-ui/lib/theme-chalk/button.css';
import 'element-ui/lib/theme-chalk/input.css';
import 'element-ui/lib/theme-chalk/table.css';
import 'element-ui/lib/theme-chalk/table-column.css';
import 'element-ui/lib/theme-chalk/pagination.css';
import 'element-ui/lib/theme-chalk/drawer.css';
import 'element-ui/lib/theme-chalk/loading.css';
import 'element-ui/lib/theme-chalk/scrollbar.css';
import 'element-ui/lib/theme-chalk/tooltip.css';
import 'element-ui/lib/theme-chalk/select.css';
import 'element-ui/lib/theme-chalk/option.css';
import 'element-ui/lib/theme-chalk/input-number.css';
import 'element-ui/lib/theme-chalk/tag.css';
import 'element-ui/lib/theme-chalk/alert.css';
import 'element-ui/lib/theme-chalk/dialog.css';
import 'element-ui/lib/theme-chalk/tabs.css';
import 'element-ui/lib/theme-chalk/tab-pane.css';
import 'element-ui/lib/theme-chalk/radio-group.css';
import 'element-ui/lib/theme-chalk/radio-button.css';
import './assets/styles/theme.css';

import App from './App.vue';
import router from './router';

Vue.prototype.$ELEMENT = { size: 'small' };
// 按需注册项目模板实际使用的 Element UI 组件，避免未知标签导致控件未渲染。
[Button, Input, Table, TableColumn, Pagination, Drawer, Loading,
  Select, Option, InputNumber, Tag, Alert, Dialog, Tabs, TabPane,
  RadioGroup, RadioButton].forEach(component => {
  Vue.use(component);
});
Vue.config.productionTip = false;

new Vue({
  router,
  render: h => h(App)
}).$mount('#app');
