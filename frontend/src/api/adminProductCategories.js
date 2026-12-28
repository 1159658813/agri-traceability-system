import { requestJson } from './request.js';
import { currentUser } from './auth.js';

const PATH = '/api/admin/product-categories';

export function getProductCategories() {
  return requestJson(PATH, {}, {fallback:'读取农产品分类失败'});
}

export async function createProductCategory(form) {
  const account = await currentUser();
  if (!account || account.roleCode !== 'ADMIN' || !account.csrfToken)
    throw new Error('没有管理员操作权限');
  return requestJson(PATH, {
    method:'POST',
    headers:{'Content-Type':'application/json','X-CSRF-Token':account.csrfToken},
    body:JSON.stringify({categoryName:form.categoryName,sortOrder:form.sortOrder})
  }, {fallback:'新增分类失败'});
}
