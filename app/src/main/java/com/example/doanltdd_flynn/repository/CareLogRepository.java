package com.example.doanltdd_flynn.modell;
import com.google.firebase.firestore.PropertyName;

public class User {

    private String userId;package com.example.doanltdd_flynn.repository;

import com.example.doanltdd_flynn.modell.CareLog;
import com.example.doanltdd_flynn.utils.TaskHelper;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CareLogRepository {

    private FirebaseFirestore db;

    public CareLogRepository() {
        db = FirebaseFirestore.getInstance();
    }

    // Lấy đường dẫn đến nhật ký của một cây
    private CollectionReference getCareLogCollection(
            String userId, String myPlantId) {

        return db.collection("nguoi_dung")
                .document(userId)
                .collection("cay_ca_nhan")
                .document(myPlantId)
                .collection("nhat_ky");
    }

    public void insert(String userId, CareLog careLog,
                       OnSuccessListener<Void> successListener,
                       OnFailureListener failureListener) {

        String logId = getCareLogCollection(
                userId, careLog.getMyPlantId())
                .document().getId();

        careLog.setCareLogId(logId);

        TaskHelper.callbackOnce(
                getCareLogCollection(userId, careLog.getMyPlantId())
                        .document(logId)
                        .set(careLog),
                successListener, failureListener);
    }


    public void insertWithCare(String userId, CareLog careLog, String todayKey, Integer newRecord,
                               OnSuccessListener<Void> successListener,
                               OnFailureListener failureListener) {

        DocumentReference userRef = db.collection("nguoi_dung").document(userId);
        DocumentReference plantRef = userRef.collection("cay_ca_nhan").document(careLog.getMyPlantId());
        DocumentReference logRef = plantRef.collection("nhat_ky").document();

        careLog.setCareLogId(logRef.getId());

        WriteBatch batch = db.batch();
        batch.set(logRef, careLog);
        batch.update(plantRef, "ngay_cham", FieldValue.arrayUnion(todayKey));

        if (newRecord != null) {
            Map<String, Object> userData = new HashMap<>();
            userData.put("ky_luc_chuoi", newRecord);
            batch.set(userRef, userData, SetOptions.merge());
        }

        TaskHelper.callbackOnce(batch.commit(), successListener, failureListener);
    }

    // Lấy danh sách nhật ký của một cây
    public void getByMyPlantId(String userId, String myPlantId,
                               OnSuccessListener<List<CareLog>> successListener,
                               OnFailureListener failureListener) {

        getCareLogCollection(userId, myPlantId)
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    List<CareLog> careLogList = new ArrayList<>();

                    for (DocumentSnapshot document :
                            querySnapshot.getDocuments()) {

                        CareLog careLog = document.toObject(CareLog.class);

                        if (careLog != null) {
                            careLog.setCareLogId(document.getId());
                            careLogList.add(careLog);
                        }
                    }

                    successListener.onSuccess(careLogList);
                })
                .addOnFailureListener(failureListener);
    }

    // Cập nhật nhật ký
    public void update(String userId, CareLog careLog,
                       OnSuccessListener<Void> successListener,
                       OnFailureListener failureListener) {

        TaskHelper.callbackOnce(
                getCareLogCollection(userId, careLog.getMyPlantId())
                        .document(careLog.getCareLogId())
                        .set(careLog),
                successListener, failureListener);
    }

    public void delete(String userId, String myPlantId, String careLogId,
                       OnSuccessListener<Void> successListener,
                       OnFailureListener failureListener) {

        TaskHelper.callbackOnce(
                getCareLogCollection(userId, myPlantId)
                        .document(careLogId)
                        .delete(),
                successListener, failureListener);
    }

    // Xóa tất cả nhật ký của một cây
    public void deleteAllByMyPlantId(
            String userId, String myPlantId,
            OnSuccessListener<Void> successListener,
            OnFailureListener failureListener) {

        getCareLogCollection(userId, myPlantId)
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    WriteBatch batch = db.batch();

                    for (DocumentSnapshot document :
                            querySnapshot.getDocuments()) {

                        batch.delete(document.getReference());
                    }

                    batch.commit()
                            .addOnSuccessListener(successListener)
                            .addOnFailureListener(failureListener);
                })
                .addOnFailureListener(failureListener);
    }
}

    private String fullName;
    private String email;
    private String avatarUrl;
    private String createdAt;
    private String passwordHash;

   
    private int maxStreakRecord;

    
    public User() {
    }

   
    public User(String userId, String fullName, String email,
                String avatarUrl, String createdAt,
                String passwordHash, int maxStreakRecord) {

        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.avatarUrl = avatarUrl;
        this.createdAt = createdAt;
        this.passwordHash = passwordHash;
        this.maxStreakRecord = maxStreakRecord;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
    @PropertyName("ky_luc_chuoi")
    public int getMaxStreakRecord() {
        return maxStreakRecord;
    }
    @PropertyName("ky_luc_chuoi")
    public void setMaxStreakRecord(int maxStreakRecord) {
        this.maxStreakRecord = maxStreakRecord;
    }
    public void updateProfile(String fullName, String avatarUrl) {
        this.fullName = fullName;
        this.avatarUrl = avatarUrl;
    }
}

