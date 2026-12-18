package app.tracker.repositories;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import app.tracker.entities.Purchase;

@Repository
public interface RepoPurchase extends JpaRepository<Purchase, Long>{
    public List<Purchase> findPurchaseByUserId(Long userId);
    public Purchase findPurchaseById(Long id);
    public Optional<Purchase> findByIdAndUserId(Long id, Long userId);
    public List<Purchase> findAllByIdInAndUserId(Collection<Long> ids, Long userId);
}
