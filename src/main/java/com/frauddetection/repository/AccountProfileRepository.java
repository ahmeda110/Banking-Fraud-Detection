package com.frauddetection.repository;

import com.frauddetection.model.AccountProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AccountProfileRepository extends JpaRepository<AccountProfile, String> {

    @Query("SELECT a FROM AccountProfile a WHERE a.isHighRiskAccount = true ORDER BY a.fraudAlertCount DESC")
    List<AccountProfile> findHighRiskAccounts();

    @Query("SELECT a FROM AccountProfile a WHERE a.fraudAlertCount > 0 ORDER BY a.fraudAlertCount DESC")
    List<AccountProfile> findAccountsWithAlerts();
}
