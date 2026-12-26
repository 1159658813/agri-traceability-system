import test from 'node:test';
import assert from 'node:assert/strict';
import { photoEndpoint, photoUrl, validatePhoto, buildPhotoForm, PHOTO_TYPES, MAX_PHOTO_BYTES } from '../src/utils/tracePhotos.js';

const file = { name: 'photo.JPG', size: 1234 };

test('照片三种访问入口分离，路径参数编码', () => {
  assert.equal(photoEndpoint('farmer', 27), '/api/farmer/batches/27/photos');
  assert.equal(photoEndpoint('admin', 27), '/api/admin/batches/27/photos');
  assert.equal(photoEndpoint('public', 'DEMO-A/B'), '/api/public/traces/DEMO-A%2FB/photos');
  assert.equal(photoUrl(photoEndpoint('farmer', 27), 1), '/api/farmer/batches/27/photos/1');
  assert.throws(() => photoEndpoint('unknown', 1));
});

test('校验图片体积与类型，拒绝无效关联记录', () => {
  assert.equal(validatePhoto(file, 'BATCH', null), '');
  assert.equal(validatePhoto(null, 'BATCH', null), '请选择一张照片');
  assert.equal(validatePhoto({ ...file, size: MAX_PHOTO_BYTES + 1 }, 'BATCH', null), '照片不能超过5MB');
  assert.equal(validatePhoto({ ...file, name: 'photo.svg' }, 'BATCH', null), '请选择 JPG 或 PNG 图片');
  for (const type of PHOTO_TYPES.filter(item => item.value !== 'BATCH')) {
    assert.notEqual(validatePhoto(file, type.value, null), '');
    assert.notEqual(validatePhoto(file, type.value, 'bad'), '');
    assert.equal(validatePhoto(file, type.value, 27), '');
  }
});

test('默认私密；产品照片不发送关联ID，过程照片携带选中的记录ID', () => {
  const blob = new Blob(['photo'], { type: 'image/jpeg' });
  const privateForm = buildPhotoForm(blob, 'BATCH', 99, false);
  assert.equal(privateForm.get('publicVisible'), 'false');
  assert.equal(privateForm.get('relatedId'), null);
  assert.equal(privateForm.get('relatedType'), 'BATCH');
  const publicForm = buildPhotoForm(blob, 'QUALITY', '5', true);
  assert.equal(publicForm.get('publicVisible'), 'true');
  assert.equal(publicForm.get('relatedId'), '5');
  assert.equal(publicForm.get('file').size, 5);
});
