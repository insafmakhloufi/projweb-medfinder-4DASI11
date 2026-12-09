package com.medfinder.pharmacy.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pharmacies")
public class Pharmacy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 30)
    private String phone;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(name = "on_duty", nullable = false)
    private boolean onDuty;

    @Column(name = "pharmacist_username", nullable = false, length = 100)
    private String pharmacistUsername;

    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "pharmacy", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OpeningSchedule> openingSchedules = new ArrayList<>();

    public Pharmacy() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public boolean isOnDuty() {
        return onDuty;
    }

    public void setOnDuty(boolean onDuty) {
        this.onDuty = onDuty;
    }

    public String getPharmacistUsername() {
        return pharmacistUsername;
    }

    public void setPharmacistUsername(String pharmacistUsername) {
        this.pharmacistUsername = pharmacistUsername;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public List<OpeningSchedule> getOpeningSchedules() {
        return openingSchedules;
    }

    public void setOpeningSchedules(List<OpeningSchedule> openingSchedules) {
        this.openingSchedules.clear();
        if (openingSchedules != null) {
            for (OpeningSchedule schedule : openingSchedules) {
                addOpeningSchedule(schedule);
            }
        }
    }

    public void addOpeningSchedule(OpeningSchedule schedule) {
        openingSchedules.add(schedule);
        schedule.setPharmacy(this);
    }

    public void removeOpeningSchedule(OpeningSchedule schedule) {
        openingSchedules.remove(schedule);
        schedule.setPharmacy(null);
    }
}
