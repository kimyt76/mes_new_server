package com.jct.mes_new.biz.work.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class WorkOrderInfoVo {
    private Long workOrderId;
    private Long workBatchId;
    private Long workProcId;

    private Long inTranId;
    private Long outTranId;
    private Long weighInvId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate workOrderDate;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate expiryDate;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate procOrderDate;
    private Integer seq;
    private String workOrderDateSeq;
    private String areaCd;
    private String areaName;
    private String clientId;
    private String clientCd;
    private String customerCd;
    private String clientName;
    private String managerId;
    private String managerName;
    private String poNo;

    private String makeNo;
    private String lotNo;
    private String lotNo2;
    private String batchStatus;
    private String batchStatusName;

    private String procCd;
    private String itemCd;
    private String itemName;
    private String testNo;
    private String testNos;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate prodDate;

    private BigDecimal orderQty;
    private BigDecimal useQty;
    private BigDecimal prodQty;
    private BigDecimal makeQty;
    private BigDecimal prodYield;
    private BigDecimal coatingProdQty;
    private String workEquipmentCd;
    private String procStatus;
    private String procStatusName;
    private String storageCd;
    private String storageName;
    private String memo;
    private String etc;
    private String tranYn;
    private String endYn;
    private String moveStatus;
    private String chargingCnt;
    private String cappingRange;
    private String essenceStd;
    private Integer orderDist;

    private String weighOrderDate;
    private String matOrderDate;
    private String coatingOrderDate;
    private String chargeOrderDate;
    private String packingOrderDate;

    private String equipmentCd;
    private String equipmentName;

    private LocalDateTime workStartTime;
    private LocalDateTime workEndTime;

    private String userId;


    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate strDate;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private String prevProcCd;
    private String prevProcStatus;
    private String prevProcName;
    private String prevCompleteStatus;
    private String prevCompleteYn;

}
