package app.tracker.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import app.tracker.dto.PurchaseRequest;
import app.tracker.entities.Product;
import app.tracker.entities.Purchase;
import app.tracker.exception.HttpException;
import app.tracker.repositories.RepoProduct;
import app.tracker.repositories.RepoPurchase;
import app.tracker.repositories.RepoUser;

@ExtendWith(MockitoExtension.class)
class PurchaseServiceTest {

    @Mock
    private RepoPurchase repoPurchase;

    @Mock
    private RepoProduct repoProduct;

    @Mock
    private RepoUser repoUser;

    @InjectMocks
    private PurchaseService purchaseService;

    private Purchase purchase;

    @BeforeEach
    void setUp() {
        Product product = new Product();
        product.setNombre("Cafe");
        purchase = new Purchase();
        purchase.setId(10L);
        purchase.setCantidad(2);
        purchase.setPrecio(3.50);
        purchase.setProduct(product);
    }

    @Test
    void updateOnlyCantidadPersistsChange() {
        when(repoPurchase.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(purchase));
        PurchaseRequest update = new PurchaseRequest(null, 5, -1);

        purchaseService.updatePurchase(10L, update, 1L);

        assertEquals(5, purchase.getCantidad());
        verify(repoPurchase).save(purchase);
    }

    @Test
    void updateOnlyPrecioPersistsChange() {
        when(repoPurchase.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(purchase));
        PurchaseRequest update = new PurchaseRequest(null, -1, 4.25);

        purchaseService.updatePurchase(10L, update, 1L);

        assertEquals(4.25, purchase.getPrecio());
        verify(repoPurchase).save(purchase);
    }

    @Test
    void updateRecordOfAnotherUserReturns404AndDoesNotSave() {
        when(repoPurchase.findByIdAndUserId(10L, 2L)).thenReturn(Optional.empty());
        PurchaseRequest update = new PurchaseRequest(null, 9, -1);

        HttpException ex = assertThrows(HttpException.class,
                () -> purchaseService.updatePurchase(10L, update, 2L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
        verify(repoPurchase, never()).save(any());
    }

    @Test
    void deleteOwnRecordsDeletesThem() {
        when(repoPurchase.findAllByIdInAndUserId(List.of(10L), 1L))
                .thenReturn(List.of(purchase));

        purchaseService.deletePurchase(List.of(10L), 1L);

        verify(repoPurchase).deleteAll(List.of(purchase));
    }

    @Test
    void deleteWithRecordOfAnotherUserReturns404AndDeletesNothing() {
        when(repoPurchase.findAllByIdInAndUserId(List.of(10L, 11L), 1L))
                .thenReturn(List.of(purchase));

        HttpException ex = assertThrows(HttpException.class,
                () -> purchaseService.deletePurchase(List.of(10L, 11L), 1L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
        verify(repoPurchase, never()).deleteAll(any());
    }
}
