import { TestBed } from '@angular/core/testing';
import { CartService } from './cart.service';
import { Product } from './product.model';

describe('CartService', () => {
  const product = (id: number, chapterId = id): Product => ({
    id,
    title: `Product ${id}`,
    description: null,
    productType: 'CHAPTER',
    pricePaise: 1000,
    accessDays: null,
    chapters: [{ id: chapterId, title: `Chapter ${chapterId}`, chapterNumber: 1, description: null, free: false, subjectId: 1 }]
  });
  let cart: CartService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    cart = TestBed.inject(CartService);
    cart.clear();
  });

  it('adds products and removes them from the cart', () => {
    expect(cart.add(product(1))).toBe('added');
    expect(cart.count).toBe(1);
    cart.remove(1);
    expect(cart.items).toEqual([]);
  });

  it('does not add the same product twice', () => {
    cart.add(product(1));
    expect(cart.add(product(1))).toBe('duplicate');
    expect(cart.count).toBe(1);
  });

  it('rejects products whose chapters overlap or have no content', () => {
    cart.add(product(1, 7));
    expect(cart.add(product(2, 7))).toBe('overlap');
    expect(cart.add({ ...product(3), chapters: [] })).toBe('invalid');
    expect(cart.count).toBe(1);
  });

  it('limits cart entries to the backend checkout maximum', () => {
    for (let id = 1; id <= 20; id++) {
      expect(cart.add(product(id))).toBe('added');
    }
    expect(cart.add(product(21))).toBe('limit');
    expect(cart.count).toBe(20);
  });
});