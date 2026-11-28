package com.kcalgoal.user;
import jakarta.persistence.*;
import java.time.*;

import java.util.UUID;

@Entity 
@Table (name= "users")
public class User {

    @Id 
    @GeneratedValue (strategy= GenerationType.UUID)
    private UUID id;

    @Column(nullable= false, length = 30)
    private String username;

    @Column(nullable = false, length=254)
    private String email;

    @Column(nullable= false)
    private String passwordHash;

    private Instant emailVerifiedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable= false, length= 20)
    private UserStatus status = UserStatus.ACTIVE;
    
    @Column(nullable= false, length= 20)
    private String termsVersion;

    @Column(nullable = false)
    private Instant termsAcceptedAt;

    private Instant deletionRequestedAt;

        @Column(nullable = false)
    private int failedLoginAttempts = 0;

    @Column(nullable = false)
    private int lockoutCount = 0;

    private Instant lockedUntil;

    @Column(nullable = false, updatable= false)
    private Instant createdAt;

    @Column(nullable =false)
    private Instant updatedAt;

    protected User(){
        //for JPA to load rows
    }

    public User (String username, String email, String passwordHash, String termsVersion, Instant termsAcceptedAt){
        this.username = username;
        this.email= email;
        this.passwordHash= passwordHash;
        this.termsVersion= termsVersion;
        this.termsAcceptedAt= termsAcceptedAt;

    }

    @PrePersist 
    void onCreate(){
        Instant now = Instant.now();
        this.createdAt= now;
        this.updatedAt= now;

    }

    @PreUpdate void onUpdate(){
        this.updatedAt = Instant.now();

    }

    //getters
    public UUID getId(){
        return id;
    }
    public String getUsername(){
        return username;
    }
    public String getEmail(){
        return email;
    }
    public String getPasswordHash(){
        return passwordHash;
    }
    public Instant getEmailVerifiedAt(){
        return emailVerifiedAt;
    }
    public UserStatus getStatus(){
        return status;
    }    
    public  String getTermsVersion(){
        return termsVersion;
    }
    public Instant getTermsAcceptedAt(){
        return termsAcceptedAt;
    }
    public Instant getDeletionRequestedAt(){
        return deletionRequestedAt;
    }
    public Instant getCreatedAt(){
        return  createdAt;
    }
    public Instant getUpdatedAt(){
        return updatedAt;
    }
    public boolean isEmailVerified(){
    return emailVerifiedAt != null;
}

        public int getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    public int getLockoutCount() {
        return lockoutCount;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public void clearLoginFailures() {
        failedLoginAttempts = 0;
        lockoutCount = 0;
        lockedUntil = null;
    }

    /** Counts a wrong password. Returns true when this failure starts a lockout. */
    public boolean registerFailedLogin(Instant now, int maxAttempts, Duration base, Duration cap) {
        failedLoginAttempts++;
        if (failedLoginAttempts < maxAttempts) {
            return false;
        }
        lockoutCount++;
        failedLoginAttempts = 0;
        // 1st lockout = base, 2nd = 2 x base, 3rd = 4 x base ... never longer than cap
        Duration length = base.multipliedBy(1L << Math.min(lockoutCount - 1, 20));
        if (length.compareTo(cap) > 0) {
            length = cap;
        }
        lockedUntil = now.plus(length);
        return true;
    }

    //setters
    public void setUsername(String username){
        this.username = username;
    }

    public void setEmail(String email){
     this.email= email;}
    
     public void setPasswordHash(String passwordHash){
        this.passwordHash= passwordHash;}

     public void setTermsVersion(String termsVersion){   
        this.termsVersion= termsVersion;}

     public void setTermsAcceptedAt(Instant termsAcceptedAt){
         this.termsAcceptedAt= termsAcceptedAt;

     }

     public void setEmailVerifiedAt(Instant emailVerifiedAt) {
         this.emailVerifiedAt = emailVerifiedAt;
     }

     public void setStatus(UserStatus status) {
         this.status = status;
     }

     public void setDeletionRequestedAt(Instant deletionRequestedAt) {
         this.deletionRequestedAt = deletionRequestedAt;
     }

       
       
}
