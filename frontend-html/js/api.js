/* ── API Configuration ── */
const BASE_URL = 'http://localhost:8080/api';

function getToken() { return localStorage.getItem('sv_token'); }
function getUser()  { const u = localStorage.getItem('sv_user'); return u ? JSON.parse(u) : null; }
function getSessionId() {
  let sid = localStorage.getItem('sv_session');
  if (!sid) { sid = 'guest_' + Math.random().toString(36).substr(2,12); localStorage.setItem('sv_session', sid); }
  return sid;
}

async function request(method, endpoint, data = null, isFormData = false) {
  const headers = {};
  const token = getToken();
  if (token) headers['Authorization'] = `Bearer ${token}`;
  if (!isFormData) headers['Content-Type'] = 'application/json';

  const opts = { method, headers };
  if (data) opts.body = isFormData ? data : JSON.stringify(data);

  const res = await fetch(BASE_URL + endpoint, opts);
  if (res.status === 401) { localStorage.removeItem('sv_token'); localStorage.removeItem('sv_user'); window.location.href = '/login.html'; return; }

  const json = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(json.message || 'Request failed');
  return json;
}

const api = {
  get:    (url)        => request('GET',    url),
  post:   (url, data)  => request('POST',   url, data),
  put:    (url, data)  => request('PUT',    url, data),
  patch:  (url, data)  => request('PATCH',  url, data),
  delete: (url)        => request('DELETE', url),
  postForm: (url, fd)  => request('POST',   url, fd, true),
};

/* ── AUTH ── */
const authAPI = {
  login:    (d) => api.post('/auth/login',    d),
  register: (d) => api.post('/auth/register', d),
};

/* ── PRODUCTS ── */
const productAPI = {
  getAll:      (p={}) => api.get('/products?' + new URLSearchParams(p)),
  getById:     (id)   => api.get(`/products/${id}`),
  search:      (kw,p={}) => api.get('/products/search?' + new URLSearchParams({keyword:kw,...p})),
  filter:      (p={}) => api.get('/products/filter?' + new URLSearchParams(Object.fromEntries(Object.entries(p).filter(([,v])=>v!=null&&v!='')))),
  getFeatured: ()     => api.get('/products/featured'),
  getBrands:   ()     => api.get('/products/brands'),
  getByCategory:(id,p={}) => api.get(`/products/category/${id}?` + new URLSearchParams(p)),
  create:      (fd)   => api.postForm('/products', fd),
  update:      (id,d) => api.put(`/products/${id}`, d),
  delete:      (id)   => api.delete(`/products/${id}`),
  updateStock: (id,size,stock) => api.patch(`/products/${id}/stock?size=${size}&stock=${stock}`),
};

/* ── CATEGORIES ── */
const categoryAPI = {
  getAll:  ()     => api.get('/categories'),
  getById: (id)   => api.get(`/categories/${id}`),
  create:  (d)    => api.post('/categories', d),
  update:  (id,d) => api.put(`/categories/${id}`, d),
  delete:  (id)   => api.delete(`/categories/${id}`),
};

/* ── CART ── */
const cartAPI = {
  getCart:    (sessionId) => api.get(`/cart${sessionId ? '?sessionId='+sessionId : ''}`),
  addItem:    (d)         => api.post('/cart/add', d),
  updateItem: (itemId,qty,sid) => api.patch(`/cart/items/${itemId}?quantity=${qty}${sid?'&sessionId='+sid:''}`),
  removeItem: (itemId,sid)     => api.delete(`/cart/items/${itemId}${sid?'?sessionId='+sid:''}`),
  clear:      (sid)            => api.delete(`/cart/clear${sid?'?sessionId='+sid:''}`),
  merge:      (sid)            => api.post(`/cart/merge?sessionId=${sid}`),
};

/* ── WISHLIST ── */
const wishlistAPI = {
  getWishlist: ()    => api.get('/wishlist'),
  add:    (pid)      => api.post(`/wishlist/${pid}`),
  remove: (pid)      => api.delete(`/wishlist/${pid}`),
  check:  (pid)      => api.get(`/wishlist/${pid}/check`),
};

/* ── ORDERS ── */
const orderAPI = {
  placeOrder:    (d)              => api.post('/orders/place', d),
  verifyPayment: (d)              => api.post('/orders/verify-payment', d),
  getMyOrders:   (p={})           => api.get('/orders/my-orders?' + new URLSearchParams(p)),
  getById:       (id)             => api.get(`/orders/${id}`),
  cancelOrder:   (id)             => api.post(`/orders/${id}/cancel`),
  getAllOrders:   (p={})           => api.get('/orders?' + new URLSearchParams(p)),
  updateStatus:  (id,status,msg,loc) => api.patch(`/orders/${id}/status?status=${status}&message=${encodeURIComponent(msg||'')}${loc?'&location='+loc:''}`),
  assignDelivery:(id,dpId)        => api.patch(`/orders/${id}/assign-delivery?deliveryPersonId=${dpId}`),
};

/* ── REVIEWS ── */
const reviewAPI = {
  getByProduct: (pid) => api.get(`/reviews/product/${pid}`),
  add:          (d)   => api.post('/reviews', d),
  delete:       (id)  => api.delete(`/reviews/${id}`),
};

/* ── ADMIN ── */
const adminAPI = {
  getDashboard:        ()  => api.get('/admin/dashboard'),
  getAllUsers:          ()  => api.get('/admin/users'),
  getDeliveryPersons:  ()  => api.get('/admin/delivery-persons'),
  createDeliveryPerson:(d) => api.post('/admin/delivery-persons', d),
  toggleUser:          (id)=> api.patch(`/admin/users/${id}/toggle-status`),
  salesReport:         ()  => fetch(BASE_URL+'/admin/reports/sales',{headers:{Authorization:'Bearer '+getToken()}}),
  inventoryReport:     ()  => fetch(BASE_URL+'/admin/reports/inventory',{headers:{Authorization:'Bearer '+getToken()}}),
};

/* ── DELIVERY ── */
const deliveryAPI = {
  getMyOrders:     ()            => api.get('/delivery/orders'),
  updateLocation:  (id,d)        => api.patch(`/delivery/orders/${id}/location`, d),
  updateStatus:    (id,status,msg) => api.patch(`/delivery/orders/${id}/status?status=${status}&message=${encodeURIComponent(msg||'')}`),
};
