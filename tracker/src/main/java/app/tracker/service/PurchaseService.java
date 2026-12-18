package app.tracker.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import app.tracker.dto.PurchaseDTO;
import app.tracker.dto.PurchaseRequest;
import app.tracker.entities.Product;
import app.tracker.entities.Purchase;
import app.tracker.entities.User;
import app.tracker.exception.HttpException;
import app.tracker.repositories.RepoProduct;
import app.tracker.repositories.RepoPurchase;
import app.tracker.repositories.RepoUser;
import jakarta.transaction.Transactional;

@Service
public class PurchaseService {
    @Autowired
    private RepoPurchase repoPurchase;

    @Autowired
    private RepoProduct repoProduct;

    @Autowired
    private RepoUser repoUser;

    @Transactional //si algo falla evita guardar datos a medias
    public void storeRecords(List<PurchaseRequest> records, Long userId) {
        List<Purchase> recordToSave = new ArrayList<>();
        User user = repoUser.findUserById(userId);
        for(int i = 0; i < records.size(); i++) {
            //Por cada i creamos una nueva venta 
            Purchase newPurchase = new Purchase();
            String nombre = records.get(i).getNombre();
            int cantidad = records.get(i).getCantidad();
            double precio = records.get(i).getPrecio();

            newPurchase.setFecha(LocalDate.now());
            newPurchase.setCantidad(cantidad);
            newPurchase.setPrecio(precio);

            Product product = repoProduct.findProductByNombre(nombre);
            if(product == null) {
                Product newProduct = new Product();
                newProduct.setNombre(nombre);
                product = repoProduct.save(newProduct);
            }
            
            newPurchase.setUser(user);
            newPurchase.setProduct(product);

            recordToSave.add(newPurchase);
        }
        repoPurchase.saveAll(recordToSave);
    }

    @Transactional
    public void deletePurchase(List<Long> purchasesId, Long userId) {
        // Solo se borran registros del usuario autenticado: si algún id no
        // existe o pertenece a otro usuario, no se borra nada (404).
        List<Purchase> owned = repoPurchase.findAllByIdInAndUserId(purchasesId, userId);
        if (owned.size() != purchasesId.stream().distinct().count()) {
            throw new HttpException(HttpStatus.NOT_FOUND, "Registro no encontrado");
        }
        repoPurchase.deleteAll(owned);
    }

    public List<PurchaseDTO> getRecords(Long userId) {
    return repoPurchase.findPurchaseByUserId(userId).stream()
      .map(purchase -> new PurchaseDTO(
            purchase.getId(),
            purchase.getProduct().getNombre(),
            purchase.getCantidad(),
            purchase.getPrecio(),
            purchase.getFecha()
        ))
        .toList(); 
    }

    @Transactional
    public void updatePurchase(Long purchaseId, PurchaseRequest purchaseUpdate, Long userId) {
        // La búsqueda incluye el usuario: un registro ajeno se trata como
        // inexistente (404) para no filtrar información de otros usuarios.
        Purchase actualPurchase = repoPurchase.findByIdAndUserId(purchaseId, userId)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, "Registro no encontrado"));

        if(purchaseUpdate.getCantidad() != -1) {
            actualPurchase.setCantidad(purchaseUpdate.getCantidad());
        }
        if(purchaseUpdate.getPrecio() != -1) {
            actualPurchase.setPrecio(purchaseUpdate.getPrecio());
        }
        if(purchaseUpdate.getNombre() != null && !purchaseUpdate.getNombre().isBlank()) {
            Product actualProduct = repoProduct.findProductByNombre(purchaseUpdate.getNombre());

            if(actualProduct == null) {
                Product newProduct = new Product();
                newProduct.setNombre(purchaseUpdate.getNombre());
                actualProduct = repoProduct.save(newProduct);
            }

            actualPurchase.setProduct(actualProduct);
        }
        // Guardar siempre: antes solo se guardaba si cambiaba el nombre y
        // los cambios de cantidad/precio solos se perdían.
        repoPurchase.save(actualPurchase);
    }

}
