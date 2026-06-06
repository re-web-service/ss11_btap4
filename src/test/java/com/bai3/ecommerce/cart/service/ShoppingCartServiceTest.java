package com.bai3.ecommerce.cart.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.bai3.ecommerce.exception.InsufficientStockException;
import com.bai3.ecommerce.model.CartItem;
import com.bai3.ecommerce.model.Product;
import com.bai3.ecommerce.model.ShoppingCart;
import com.bai3.ecommerce.repository.CartRepository;
import com.bai3.ecommerce.repository.ProductRepository;

import java.util.Optional;

import com.bai3.ecommerce.service.ShoppingCartService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Kiểm thử toàn diện dịch vụ Giỏ hàng (ShoppingCartService)")
class ShoppingCartServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartRepository cartRepository;

    @InjectMocks
    private ShoppingCartService shoppingCartService;

    @Captor
    private ArgumentCaptor<ShoppingCart> cartCaptor;

    private final Long userId = 1L;
    private final Long productId = 100L;
    private Product mockProduct;
    private ShoppingCart mockCart;

    @BeforeEach
    void setUp() {
        mockProduct = new Product(productId, "Sản phẩm chiến lược X", 150000.0, 10);
        mockCart = new ShoppingCart(userId);
        mockCart.setId(55L);
    }

    // =========================================================================
    // 1. CÁC KỊCH BẢN THÀNH CÔNG (HAPPY PATHS)
    // =========================================================================

    @Test
    @DisplayName("HP01: Thêm sản phẩm mới vào giỏ hàng hiện có thành công")
    void addProductToCart_Success_NewItemToExistingCart() {
        when(productRepository.findById(productId)).thenReturn(mockProduct);
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(mockCart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShoppingCart result = shoppingCartService.addProductToCart(userId, productId, 3);

        assertNotNull(result);
        verify(cartRepository).save(cartCaptor.capture());
        ShoppingCart savedCart = cartCaptor.getValue();

        assertEquals(1, savedCart.getItems().size());
        assertEquals(3, savedCart.getItems().get(0).getQuantity());
    }

    @Test
    @DisplayName("HP02: Thêm sản phẩm đã có sẵn trong giỏ -> Cộng dồn số lượng")
    void addProductToCart_Success_AccumulateQuantity() {
        CartItem existingItem = new CartItem(productId, 2);
        mockCart.addItem(existingItem);

        when(productRepository.findById(productId)).thenReturn(mockProduct);
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(mockCart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.addProductToCart(userId, productId, 4);

        verify(cartRepository).save(cartCaptor.capture());
        ShoppingCart savedCart = cartCaptor.getValue();

        assertEquals(1, savedCart.getItems().size());
        assertEquals(6, savedCart.getItems().get(0).getQuantity());
    }

    @Test
    @DisplayName("HP03: Cập nhật số lượng sản phẩm trong giỏ thành công")
    void updateProductQuantity_Success() {
        CartItem item = new CartItem(productId, 2);
        mockCart.addItem(item);

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(mockCart));
        when(productRepository.findById(productId)).thenReturn(mockProduct);
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.updateProductQuantity(userId, productId, 8);

        verify(cartRepository).save(cartCaptor.capture());
        ShoppingCart savedCart = cartCaptor.getValue();

        assertEquals(8, savedCart.getItems().get(0).getQuantity());
    }

    @Test
    @DisplayName("HP04: Xóa sản phẩm ra khỏi giỏ hàng thành công")
    void removeProductFromCart_Success() {
        CartItem item = new CartItem(productId, 5);
        mockCart.addItem(item);

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(mockCart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.removeProductFromCart(userId, productId);

        verify(cartRepository).save(cartCaptor.capture());
        ShoppingCart savedCart = cartCaptor.getValue();

        assertTrue(savedCart.getItems().isEmpty());
    }

    // =========================================================================
    // 2. CÁC KỊCH BẢN THẤT BẠI (UNHAPPY PATHS)
    // =========================================================================

    @Test
    @DisplayName("UP01: Thêm thất bại khi truyền số lượng không hợp lệ (<=0)")
    void addProductToCart_ThrowsException_WhenQuantityIsInvalid() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            shoppingCartService.addProductToCart(userId, productId, 0);
        });

        assertEquals("Quantity must be positive", exception.getMessage());
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("UP02: Thêm thất bại vì sản phẩm không tồn tại trong DB")
    void addProductToCart_ThrowsException_WhenProductNotFound() {
        when(productRepository.findById(productId)).thenReturn(null);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            shoppingCartService.addProductToCart(userId, productId, 2);
        });

        assertEquals("Product not found", exception.getMessage());
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("UP03: Thêm thất bại do vượt quá số lượng tồn kho gốc")
    void addProductToCart_ThrowsException_WhenInsufficientStock() {
        mockProduct.setStock(5);
        when(productRepository.findById(productId)).thenReturn(mockProduct);
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(mockCart));

        InsufficientStockException exception = assertThrows(InsufficientStockException.class, () -> {
            shoppingCartService.addProductToCart(userId, productId, 6);
        });

        assertTrue(exception.getMessage().contains("Not enough stock for product"));
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("UP04: Cập nhật số lượng thất bại về giá trị âm (<=0)")
    void updateProductQuantity_ThrowsException_WhenNewQuantityIsInvalid() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            shoppingCartService.updateProductQuantity(userId, productId, -5);
        });

        assertEquals("Quantity must be positive", exception.getMessage());
        verify(cartRepository, never()).save(any());
    }

    // =========================================================================
    // 3. KỊCH BẢN PHỨC TẠP & BIÊN TRÊN (ADVANCED COMPLEX SCENARIOS)
    // =========================================================================

    @Test
    @DisplayName("CS01: Tự động khởi tạo giỏ hàng mới hoàn toàn nếu chưa từng tồn tại")
    void addProductToCart_Success_AutomaticallyCreateNewCart() {
        when(productRepository.findById(productId)).thenReturn(mockProduct);
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        shoppingCartService.addProductToCart(userId, productId, 2);

        verify(cartRepository).save(cartCaptor.capture());
        ShoppingCart newlyCreatedCart = cartCaptor.getValue();

        assertNotNull(newlyCreatedCart);
        assertEquals(userId, newlyCreatedCart.getUserId());
        assertEquals(1, newlyCreatedCart.getItems().size());
    }

    @Test
    @DisplayName("CS02: Lỗi Concurrency - Cập nhật số lượng vượt quá tồn kho mới sau khi kho bị giảm")
    void updateProductQuantity_ThrowsException_WhenStockReducedByAnotherUser() {
        CartItem itemInCart = new CartItem(productId, 5);
        mockCart.addItem(itemInCart);

        // Giả lập: User khác mua hàng khiến stock bị giật sụt từ 10 xuống còn 4
        mockProduct.setStock(4);

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(mockCart));
        when(productRepository.findById(productId)).thenReturn(mockProduct);

        // Cố tình update số lượng lên 7 (7 > 4) -> Phải ném lỗi kho
        InsufficientStockException exception = assertThrows(InsufficientStockException.class, () -> {
            shoppingCartService.updateProductQuantity(userId, productId, 7);
        });

        assertTrue(exception.getMessage().contains("Not enough stock for product"));
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("CS03: Xóa sản phẩm khỏi giỏ hàng thành công ngay cả khi sản phẩm đó bị xóa khỏi DB hệ thống")
    void removeProductFromCart_Success_EvenWhenProductIsDeletedFromSystem() {
        CartItem item = new CartItem(productId, 2);
        mockCart.addItem(item);

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(mockCart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShoppingCart updatedCart = shoppingCartService.removeProductFromCart(userId, productId);

        verify(cartRepository).save(cartCaptor.capture());
        ShoppingCart finalCart = cartCaptor.getValue();

        assertTrue(finalCart.getItems().isEmpty());
    }
}
