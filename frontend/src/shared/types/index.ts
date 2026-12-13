export type Role = 'ADMIN' | 'CUSTOMER';

export interface User {
  id: string;
  name: string;
  email: string;
  role: Role;
}

export interface Session {
  accessToken: string;
  user: User;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface Product {
  id: string;
  name: string;
  description: string;
  category: string;
  price: number;
  active: boolean;
  version: number;
}

export interface ProductInput {
  name: string;
  description: string;
  category: string;
  price: number;
}

export interface Availability {
  quantity: number;
  productId: string;
  available: boolean;
}

export interface StockLevel {
  productId: string;
  productName: string;
  active: boolean;
  availableQuantity: number;
}

export interface StockMovement {
  id: string;
  quantityDelta: number;
  type: 'RESTOCK' | 'ORDER_DEDUCTION';
  note: string | null;
  createdAt: string;
}

export interface OrderLine {
  productId: string;
  quantity: number;
}

export interface Order {
  id: string;
  status: 'CREATED';
  total: number;
  createdAt: string;
  items: {
    productId: string;
    productName: string;
    quantity: number;
    unitPrice: number;
    subtotal: number;
  }[];
}
