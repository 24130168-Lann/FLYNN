package com.example.doanltdd_flynn.repository;

import com.example.doanltdd_flynn.modell.CareLog;
import com.example.doanltdd_flynn.modell.MyPlant;
import com.example.doanltdd_flynn.utils.ChuoiUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;


public class LocalTestStore {

    private static final List<MyPlant> plants = new ArrayList<>();
    private static final List<CareLog> careLogs = new ArrayList<>();

    private LocalTestStore() {
        // Không tạo đối tượng từ bên ngoài.
    }



    public static synchronized void addPlant(MyPlant plant) {

        if (plant == null) {
            return;
        }

        if (plant.getMyPlantId() == null
                || plant.getMyPlantId().trim().isEmpty()) {

            plant.setMyPlantId(UUID.randomUUID().toString());
        }

        if (plant.getCareDays() == null) {
            plant.setCareDays(new ArrayList<>());
        }

        plants.add(plant);
    }

    public static synchronized MyPlant getPlant(String plantId) {

        if (plantId == null) {
            return null;
        }

        for (MyPlant plant : plants) {

            if (plantId.equals(plant.getMyPlantId())) {
                return plant;
            }
        }

        return null;
    }

    public static synchronized List<MyPlant> getPlants() {

        return new ArrayList<>(plants);
    }

    public static synchronized void deletePlant(String plantId) {

        if (plantId == null) {
            return;
        }

        plants.removeIf(plant ->
                plantId.equals(plant.getMyPlantId())
        );

        // Xóa nhật ký thuộc cây đã xóa.
        careLogs.removeIf(log ->
                plantId.equals(log.getMyPlantId())
        );
    }



    public static synchronized void addCareLog(CareLog log) {

        if (log == null || log.getMyPlantId() == null) {
            return;
        }

        MyPlant plant = getPlant(log.getMyPlantId());

        if (plant == null) {
            return;
        }

        if (log.getCareLogId() == null
                || log.getCareLogId().trim().isEmpty()) {

            log.setCareLogId(UUID.randomUUID().toString());
        }

        careLogs.add(log);

        // Chỉ nhật ký hôm nay mới cập nhật ngày chăm sóc.
        String today = ChuoiUtil.today();

        if (today.equals(log.getCareDate())) {

            List<String> careDays = plant.getCareDays();

            if (careDays == null) {
                careDays = new ArrayList<>();
            }

            if (!careDays.contains(today)) {
                careDays.add(today);
            }

            plant.setCareDays(careDays);
        }
    }

    public static synchronized void updateCareLog(CareLog updatedLog) {

        if (updatedLog == null
                || updatedLog.getCareLogId() == null) {
            return;
        }

        for (int i = 0; i < careLogs.size(); i++) {

            CareLog oldLog = careLogs.get(i);

            if (updatedLog.getCareLogId().equals(
                    oldLog.getCareLogId())) {

                careLogs.set(i, updatedLog);
                return;
            }
        }
    }

    public static synchronized CareLog getCareLog(String logId) {

        if (logId == null) {
            return null;
        }

        for (CareLog log : careLogs) {

            if (logId.equals(log.getCareLogId())) {
                return log;
            }
        }

        return null;
    }

    public static synchronized List<CareLog> getCareLogs(
            String plantId) {

        List<CareLog> result = new ArrayList<>();

        if (plantId == null) {
            return result;
        }

        for (CareLog log : careLogs) {

            if (plantId.equals(log.getMyPlantId())) {
                result.add(log);
            }
        }

        // Sắp xếp ngày mới nhất lên trước.
        Collections.sort(result, new Comparator<CareLog>() {
            @Override
            public int compare(CareLog log1, CareLog log2) {

                String date1 = log1.getCareDate() == null
                        ? ""
                        : log1.getCareDate();

                String date2 = log2.getCareDate() == null
                        ? ""
                        : log2.getCareDate();

                return date2.compareTo(date1);
            }
        });

        return result;
    }

    public static synchronized void deleteCareLog(
            String plantId,
            String logId) {

        if (plantId == null || logId == null) {
            return;
        }

        careLogs.removeIf(log ->
                plantId.equals(log.getMyPlantId())
                        && logId.equals(log.getCareLogId())
        );


    }



    public static synchronized void clearAll() {

        plants.clear();
        careLogs.clear();
    }
}
