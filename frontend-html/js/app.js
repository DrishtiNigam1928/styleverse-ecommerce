/* ── TOAST ── */
function showToast(msg, type = 'success') {
  let container = document.getElementById('toast-container');
  if (!container) { container = document.createElement('div'); container.id = 'toast-container'; document.body.appendChild(container); }
  const toast = document.createElement('div');
  toast.className = `toast ${type}`;
  const icons = { success: '✅', error: '❌', info: 'ℹ️', warning: '⚠️' };
  toast.innerHTML = `<span>${icons[type]||'✅'}</span><span>${msg}</span>`;
  container.appendChild(toast);
  setTimeout(() => { toast.style.opacity = '0'; toast.style.transition = 'opacity 0.4s'; setTimeout(() => toast.remove(), 400); }, 3000);
}

/* ── AUTH HELPERS ── */
function getUser()  { try { return JSON.parse(localStorage.getItem('sv_user')); } catch { return null; } }
function getToken() { return localStorage.getItem('sv_token'); }
function isLoggedIn() { return !!getToken(); }
function requireAuth(role) {
  const user = getUser();
  if (!user) { window.location.href = '/login.html'; return false; }
  if (role && user.role !== role) { window.location.href = '/index.html'; return false; }
  return true;
}
function requireAnyRole(...roles) {
  const user = getUser();
  if (!user) { window.location.href = '/login.html'; return false; }
  if (!roles.includes(user.role)) { window.location.href = '/index.html'; return false; }
  return true;
}
function logout() {
  localStorage.removeItem('sv_token');
  localStorage.removeItem('sv_user');
  window.location.href = '/login.html';
}

/* ── SESSION ID ── */
function getSessionId() {
  let sid = localStorage.getItem('sv_session');
  if (!sid) { sid = 'g_' + Math.random().toString(36).substr(2,12); localStorage.setItem('sv_session', sid); }
  return sid;
}

/* ── CURRENCY FORMAT ── */
function formatINR(amt) { return '₹' + Number(amt).toLocaleString('en-IN', { minimumFractionDigits: 0 }); }

/* ── DATE FORMAT ── */
function formatDate(str) { return new Date(str).toLocaleDateString('en-IN', { day:'2-digit', month:'short', year:'numeric' }); }

/* ── STATUS BADGE ── */
function statusBadge(status) { return `<span class="status-badge status-${status}">${status.replace(/_/g,' ')}</span>`; }

/* ── CART COUNT ── */
async function updateCartCount() {
  const badge = document.getElementById('cart-count-badge');
  if (!badge) return;
  try {
    const user = getUser();
    const res = await cartAPI.getCart(user ? null : getSessionId());
    const count = res.data?.items?.reduce((s,i) => s + i.quantity, 0) || 0;
    badge.textContent = count;
    badge.style.display = count > 0 ? 'flex' : 'none';
  } catch {}
}

/* ── RENDER NAVBAR ── */
function renderNavbar(activePage = '') {
  const user = getUser();
  const isAdmin    = user?.role === 'ADMIN';
  const isDelivery = user?.role === 'DELIVERY_PERSON';

  const customerLinks = !isAdmin && !isDelivery ? `
    <a class="nav-link ${activePage==='wishlist'?'text-accent':''}" href="/pages/wishlist.html" title="Wishlist">❤️</a>
    <a class="nav-link position-relative ${activePage==='cart'?'text-accent':''}" href="/pages/cart.html" title="Cart">
      🛒 <span id="cart-count-badge" class="cart-badge" style="display:none">0</span>
    </a>
    <a class="nav-link ${activePage==='orders'?'text-accent':''}" href="/pages/orders.html" title="Orders">📦</a>
  ` : '';

  const adminLink   = isAdmin    ? `<a class="nav-link" href="/pages/admin/dashboard.html">⚙️ Admin</a>` : '';
  const deliveryLink= isDelivery ? `<a class="nav-link" href="/pages/delivery/dashboard.html">🚚 Delivery</a>` : '';

  const userMenu = user ? `
    <div class="dropdown">
      <button class="nav-link">👤 ${user.name.split(' ')[0]} ▾</button>
      <div class="dropdown-menu">
        ${!isAdmin && !isDelivery ? `<a class="dropdown-item" href="/pages/profile.html">My Profile</a>` : ''}
        <div class="dropdown-divider"></div>
        <button class="dropdown-item" style="color:#dc3545" onclick="logout()">🚪 Logout</button>
      </div>
    </div>
  ` : `<a class="btn btn-accent btn-sm" href="/login.html">Login</a>`;

  const html = `
    <nav class="navbar">
      <div class="navbar-inner">
        <a class="navbar-brand" href="/index.html">Style<span>Verse</span></a>
        <form class="navbar-search" onsubmit="handleSearch(event)">
          <input type="text" id="search-input" placeholder="Search clothing, brands…">
          <button type="submit">🔍</button>
        </form>
        <div class="navbar-links" id="nav-links">
          <a class="nav-link ${activePage==='home'?'text-accent':''}" href="/index.html">Home</a>
          <a class="nav-link ${activePage==='shop'?'text-accent':''}" href="/pages/products.html">Shop</a>
          ${customerLinks}
          ${adminLink}
          ${deliveryLink}
          ${userMenu}
        </div>
        <button class="hamburger" onclick="toggleMenu()">☰</button>
      </div>
    </nav>
    <div id="toast-container"></div>
  `;
  document.getElementById('navbar-root').innerHTML = html;
  if (user && !isAdmin && !isDelivery) updateCartCount();
}

function handleSearch(e) {
  e.preventDefault();
  const q = document.getElementById('search-input').value.trim();
  if (q) window.location.href = `/pages/products.html?search=${encodeURIComponent(q)}`;
}

function toggleMenu() {
  document.getElementById('nav-links').classList.toggle('open');
}

/* ── RENDER FOOTER ── */
function renderFooter() {
  document.getElementById('footer-root').innerHTML = `
    <footer>
      <div class="container">
        <div class="footer-grid">
          <div>
            <div class="footer-brand">Style<span>Verse</span></div>
            <p class="footer-desc">Your premium destination for fashion-forward clothing. Quality meets style at every price point.</p>
            <div class="footer-social">
              <a class="social-link" href="#">📷</a>
              <a class="social-link" href="#">📘</a>
              <a class="social-link" href="#">🐦</a>
              <a class="social-link" href="#">✉️</a>
            </div>
          </div>
          <div>
            <p class="footer-heading">Shop</p>
            <div class="footer-links">
              <a class="footer-link" href="/pages/products.html?gender=MEN">Men</a>
              <a class="footer-link" href="/pages/products.html?gender=WOMEN">Women</a>
              <a class="footer-link" href="/pages/products.html?gender=KIDS">Kids</a>
              <a class="footer-link" href="/pages/products.html">New Arrivals</a>
              <a class="footer-link" href="/pages/products.html">Sale</a>
            </div>
          </div>
          <div>
            <p class="footer-heading">Support</p>
            <div class="footer-links">
              <a class="footer-link" href="#">Track Order</a>
              <a class="footer-link" href="#">Returns</a>
              <a class="footer-link" href="#">Size Guide</a>
              <a class="footer-link" href="#">Contact Us</a>
              <a class="footer-link" href="#">FAQ</a>
            </div>
          </div>
          <div>
            <p class="footer-heading">Newsletter</p>
            <p style="font-size:0.88rem;color:rgba(255,255,255,0.65);margin-bottom:12px">Subscribe for exclusive offers and style updates.</p>
            <div class="input-group">
              <input class="form-control" type="email" placeholder="Your email address" style="background:rgba(255,255,255,0.1);border:none;color:#fff">
              <button class="btn btn-accent" style="border-radius:0 8px 8px 0">Subscribe</button>
            </div>
          </div>
        </div>
        <div class="footer-divider"></div>
        <div class="footer-bottom">
          <span>© 2024 StyleVerse. All rights reserved.</span>
          <div style="display:flex;gap:20px">
            <a class="footer-link" href="#">Privacy Policy</a>
            <a class="footer-link" href="#">Terms of Service</a>
          </div>
        </div>
      </div>
    </footer>
  `;
}

/* ── PRODUCT CARD BUILDER ── */
function buildProductCard(p) {
  const img = p.images?.find(i=>i.isPrimary)?.imageUrl || p.images?.[0]?.imageUrl || 'https://via.placeholder.com/300x380?text=No+Image';
  const price = p.discountPrice || p.price;
  const sizes = (p.sizes||[]).filter(s=>s.stock>0).slice(0,5);
  return `
    <div class="product-card">
      <a href="/pages/product-detail.html?id=${p.id}">
        <div class="product-card-img">
          <img src="${img}" alt="${p.name}" loading="lazy">
          ${p.discountPercentage>0?`<span class="badge-discount">-${p.discountPercentage}%</span>`:''}
          <button class="wish-btn" onclick="toggleWishlist(event,${p.id})" data-pid="${p.id}">❤️</button>
        </div>
      </a>
      <div class="product-info">
        <p class="product-brand">${p.brand}</p>
        <a href="/pages/product-detail.html?id=${p.id}" style="color:inherit"><p class="product-name">${p.name}</p></a>
        ${p.rating>0?`<div class="product-rating"><span class="star">★</span>${p.rating?.toFixed(1)} (${p.reviewCount})</div>`:''}
        <div class="product-price">
          <span class="price-current">${formatINR(price)}</span>
          ${p.discountPrice?`<span class="price-original">${formatINR(p.price)}</span>`:''}
        </div>
        <div class="size-chips" id="sizes-${p.id}">
          ${sizes.map(s=>`<button class="size-chip" onclick="selectSize(event,'${p.id}','${s.size}')">${s.size}</button>`).join('')}
        </div>
      </div>
      <div class="product-card-footer">
        <button class="btn btn-dark btn-full btn-sm" onclick="addToCartQuick(${p.id})">
          ${sizes.length===0?'Out of Stock':'Add to Cart'}
        </button>
      </div>
    </div>
  `;
}

const selectedSizes = {};
function selectSize(e, pid, size) {
  e.stopPropagation();
  selectedSizes[pid] = size;
  document.querySelectorAll(`#sizes-${pid} .size-chip`).forEach(c => c.classList.remove('active'));
  e.target.classList.add('active');
}

async function addToCartQuick(pid) {
  const user = getUser();
  const size = selectedSizes[pid];
  if (!size) { showToast('Please select a size first', 'info'); return; }
  try {
    const payload = { productId: pid, size, quantity: 1 };
    if (!user) payload.sessionId = getSessionId();
    await cartAPI.addItem(payload);
    showToast('Added to cart!');
    updateCartCount();
  } catch(e) { showToast(e.message, 'error'); }
}

async function toggleWishlist(e, pid) {
  e.preventDefault(); e.stopPropagation();
  if (!isLoggedIn()) { showToast('Please login to add to wishlist', 'info'); return; }
  const btn = e.target.closest('.wish-btn');
  try {
    let inWishlist = false;
    try {
      const res = await wishlistAPI.check(pid);
      inWishlist = res?.data?.inWishlist === true;
    } catch(checkErr) {
      inWishlist = false;
    }
    if (inWishlist) {
      await wishlistAPI.remove(pid);
      if (btn) { btn.classList.remove('active'); }
      showToast('Removed from wishlist', 'info');
    } else {
      await wishlistAPI.add(pid);
      if (btn) { btn.classList.add('active'); }
      showToast('Added to wishlist! ❤️');
    }
  } catch(err) {
    showToast(err.message || 'Wishlist error', 'error');
  }
}

/* ── SKELETON CARDS ── */
function skeletonCards(n = 8) {
  return Array(n).fill('<div class="skeleton" style="height:340px;border-radius:12px"></div>').join('');
}