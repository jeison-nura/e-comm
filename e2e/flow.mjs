import { chromium } from 'playwright-core';
import { mkdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

// Needs a running stack with an empty database and SEED_DEMO_DATA=false (see README).
const base = process.env.BASE_URL || 'http://localhost:18081';
const out = process.env.SCREENSHOTS_DIR || fileURLToPath(new URL('../docs/screenshots', import.meta.url));
const adminEmail = process.env.ADMIN_EMAIL || 'admin@example.com';
const adminPassword = process.env.ADMIN_PASSWORD || 'admin-password-1';
mkdirSync(out, { recursive: true });

// The containers start before Spring is ready: wait for the API.
for (let attempt = 0; ; attempt++) {
  const ready = await fetch(`${base}/api/products`).then((r) => r.ok, () => false);
  if (ready) break;
  if (attempt === 60) throw new Error(`The API at ${base} did not answer within two minutes`);
  await new Promise((resolve) => setTimeout(resolve, 2000));
}
const browser = await chromium.launch({ channel: process.env.E2E_BROWSER || 'msedge' });
const problems = [];

async function newPage() {
  const context = await browser.newContext({ viewport: { width: 1100, height: 800 } });
  const page = await context.newPage();
  page.on('pageerror', (e) => problems.push(`pageerror ${e.message}`));
  page.on('response', (r) => r.status() >= 500 && problems.push(`${r.status()} ${r.url()}`));
  return page;
}
const shot = (page, name) => page.screenshot({ path: `${out}/${name}.png`, fullPage: true });
const button = (page, name) => page.getByRole('button', { name, exact: true });

async function login(page, email, password) {
  await page.goto(`${base}/login`);
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Contraseña').fill(password);
  await button(page, 'Ingresar').click();
}

const admin = await newPage();
await login(admin, adminEmail, adminPassword);
await admin.waitForURL('**/admin/products');
for (const [name, category, price] of [['Taza de cerámica', 'hogar', '12.50'], ['Lámpara de escritorio', 'oficina', '39.90']]) {
  await admin.getByRole('link', { name: 'Nuevo producto' }).click();
  await admin.getByRole('heading', { name: 'Nuevo producto' }).waitFor();
  await admin.getByLabel('Nombre').fill(name);
  await admin.getByLabel('Descripción').fill(`${name}, producto de demostración.`);
  await admin.getByLabel('Categoría').fill(category);
  await admin.getByLabel('Precio').fill(price);
  await button(admin, 'Guardar').click();
  await admin.getByText(name).first().waitFor();
}
await shot(admin, '01-admin-productos');
await admin.getByRole('link', { name: 'Inventario' }).click();
const mug = admin.locator('li', { hasText: 'Taza de cerámica' });
await mug.getByRole('button', { name: 'Reponer' }).click();
await mug.getByLabel('Unidades a agregar').fill('3');
await mug.getByRole('button', { name: 'Agregar stock' }).click();
await mug.getByText('+3').waitFor();
await shot(admin, '02-admin-inventario');

const customer = await newPage();
await customer.goto(`${base}/register`);
await customer.getByLabel('Nombre').fill('Ana Cliente');
await customer.getByLabel('Email').fill('ana@example.com');
await customer.getByLabel('Contraseña').fill('password-123');
await shot(customer, '03-registro');
await button(customer, 'Registrarme').click();
await customer.waitForURL('**/login');
await shot(customer, '04-login');
await login(customer, 'ana@example.com', 'password-123');
await customer.waitForURL('**/products');

// The session must survive a full reload through the HttpOnly cookie.
await customer.reload();
await customer.getByRole('button', { name: /Salir/ }).waitFor();
await customer.getByText('Disponible').waitFor();
await shot(customer, '05-catalogo');
await button(customer, 'hogar').click();
await customer.getByRole('link', { name: 'Lámpara de escritorio' }).waitFor({ state: 'detached' });
await shot(customer, '06-busqueda');
await customer.getByRole('link', { name: 'Taza de cerámica' }).click();
await shot(customer, '07-detalle');
await button(customer, 'Agregar al carrito').click();
await customer.getByRole('link', { name: /Carrito/ }).click();
const plus = customer.getByRole('button', { name: 'Agregar una unidad de Taza de cerámica' });
for (let i = 0; i < 2; i++) await plus.click();
// Three in stock: the cart must not allow a fourth.
await customer.locator('button[aria-label="Agregar una unidad de Taza de cerámica"]:disabled').waitFor();
await shot(customer, '08-limite-de-stock');
await button(customer, 'Confirmar compra').click();
await customer.getByText(/Orden creada/).waitFor();
await shot(customer, '09-orden-creada');
await customer.getByRole('link', { name: 'Ver mis órdenes' }).click();
await customer.getByText(/3 × Taza/).waitFor();
await shot(customer, '10-historial');

await customer.setViewportSize({ width: 390, height: 800 });
await customer.getByRole('link', { name: 'Catálogo' }).click();
await customer.getByText('Agotado').first().waitFor();
await shot(customer, '11-movil-agotado');
const overflow = await customer.evaluate(() => document.documentElement.scrollWidth > window.innerWidth);
if (overflow) problems.push('horizontal overflow at 390px');

await customer.getByRole('button', { name: /Salir/ }).click();
await customer.waitForURL('**/login');
await customer.reload();
await customer.getByRole('link', { name: 'Registrarse' }).waitFor();

await browser.close();
console.log(problems.length ? problems.join('\n') : 'E2E OK');
