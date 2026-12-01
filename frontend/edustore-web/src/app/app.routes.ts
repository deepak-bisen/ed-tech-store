import { Routes } from '@angular/router';
import { HomePage } from './app';
import { adminGuard, studentLibraryGuard } from './auth.guard';
import { MyLibraryPage } from './library';
import { AdminChapterPdfPage } from './admin-chapter-pdf';
import { ChapterReaderPage } from './chapter-reader';
import { AdminCatalogPage } from './admin-catalog';
import { AdminOrdersPage } from './admin-orders';
import { LoginPage } from './login';
import { SignupPage } from './signup';
import { ProductDetailsPage } from './product-details';
import { CartPage } from './cart';
import { AdminProductsPage } from './admin-products';

export const routes: Routes = [
  { path: '', component: HomePage },
  { path: 'login', component: LoginPage },
  { path: 'signup', component: SignupPage },
  { path: 'products/:productId', component: ProductDetailsPage },
  { path: 'cart', component: CartPage },
  { path: 'library', component: MyLibraryPage, canActivate: [studentLibraryGuard] },
  { path: 'reader/:chapterId', component: ChapterReaderPage, canActivate: [studentLibraryGuard] },
  { path: 'admin/catalog', component: AdminCatalogPage, canActivate: [adminGuard] },
  { path: 'admin/products', component: AdminProductsPage, canActivate: [adminGuard] },
  { path: 'admin/chapters', component: AdminChapterPdfPage, canActivate: [adminGuard] },
  { path: 'admin/orders', component: AdminOrdersPage, canActivate: [adminGuard] },
  { path: '**', redirectTo: '' }
];
