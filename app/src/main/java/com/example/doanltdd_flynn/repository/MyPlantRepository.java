package com.example.doanltdd_flynn.repository;

import com.example.doanltdd_flynn.modell.MyPlant;
import com.example.doanltdd_flynn.modell.PlantHistory;
import com.example.doanltdd_flynn.utils.TaskHelper;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.List;

public class MyPlantRepository {

    private static final int BATCH_LIMIT = 400; 

    private FirebaseFirestore db;
    private CollectionReference userCollection;

    public MyPlantRepository() {
        db = FirebaseFirestore.getInstance();
        userCollection = db.collection("nguoi_dung");
    }

    // Thêm cây cá nhân
    public void insert(MyPlant myPlant,
                       OnSuccessListener<Void> successListener,
                       OnFailureListener failureListener) {

        String userId = myPlant.getUserId();

        String plantId = userCollection
                .document(userId)
                .collection("cay_ca_nhan")
                .document()
                .getId();

        myPlant.setMyPlantId(plantId);

        TaskHelper.callbackOnce(
                userCollection.document(userId)
                        .collection("cay_ca_nhan")
                        .document(plantId)
                        .set(myPlant),
                successListener, failureListener);
    }

   
    public void getByUserId(String userId,
                            OnSuccessListener<List<MyPlant>> successListener,
                            OnFailureListener failureListener) {

        userCollection.document(userId)
                .collection("cay_ca_nhan")
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    List<MyPlant> plantList = new ArrayList<>();

                    for (DocumentSnapshot document : querySnapshot.getDocuments()) {
                        MyPlant plant = document.toObject(MyPlant.class);

                        if (plant != null) {
                            plant.setMyPlantId(document.getId());
                            plantList.add(plant);
                        }
                    }

                    successListener.onSuccess(plantList);
                })
                .addOnFailureListener(failureListener);
    }

    
    public void findById(String userId, String myPlantId,
                         OnSuccessListener<MyPlant> successListener,
                         OnFailureListener failureListener) {

        userCollection.document(userId)
                .collection("cay_ca_nhan")
                .document(myPlantId)
                .get()
                .addOnSuccessListener(document -> {

                    MyPlant plant = document.toObject(MyPlant.class);

                    if (plant != null) {
                        plant.setMyPlantId(document.getId());
                    }

                    successListener.onSuccess(plant);
                })
                .addOnFailureListener(failureListener);
    }

   

    public void update(String userId, MyPlant myPlant,
                       OnSuccessListener<Void> successListener,
                       OnFailureListener failureListener) {

        TaskHelper.callbackOnce(
                userCollection.document(userId)
                        .collection("cay_ca_nhan")
                        .document(myPlant.getMyPlantId())
                        .set(myPlant),
                successListener, failureListener);
    }

    
    public void delete(String userId, String myPlantId,
                       OnSuccessListener<Void> successListener,
                       OnFailureListener failureListener) {

        TaskHelper.callbackOnce(
                userCollection.document(userId)
                        .collection("cay_ca_nhan")
                        .document(myPlantId)
                        .delete(),
                successListener, failureListener);
    }


    public void deleteWithHistory(String userId, String myPlantId, PlantHistory history,
                                  OnSuccessListener<Void> successListener,
                                  OnFailureListener failureListener) {

        DocumentReference userRef = userCollection.document(userId);
        DocumentReference plantRef = userRef.collection("cay_ca_nhan").document(myPlantId);

        plantRef.collection("nhat_ky").get()
                .addOnSuccessListener(logs -> {

                    List<DocumentReference> logRefs = new ArrayList<>();
                    for (DocumentSnapshot d : logs.getDocuments()) {
                        logRefs.add(d.getReference());
                    }

                    DocumentReference historyRef = userRef.collection("lich_su_cay").document();
                    history.setHistoryId(historyRef.getId());

                    int firstChunk = Math.min(BATCH_LIMIT, logRefs.size());
                    List<Task<Void>> commits = new ArrayList<>();

                    
                    WriteBatch main = db.batch();
                    main.set(historyRef, history);
                    main.delete(plantRef);
                    for (int i = 0; i < firstChunk; i++) {
                        main.delete(logRefs.get(i));
                    }
                    commits.add(main.commit());

                    
                    for (int i = firstChunk; i < logRefs.size(); i += BATCH_LIMIT) {
                        WriteBatch extra = db.batch();
                        int end = Math.min(i + BATCH_LIMIT, logRefs.size());
                        for (int j = i; j < end; j++) {
                            extra.delete(logRefs.get(j));
                        }
                        commits.add(extra.commit());
                    }

                    TaskHelper.callbackOnce(Tasks.whenAll(commits), successListener, failureListener);
                })
                .addOnFailureListener(failureListener);
    }
}
