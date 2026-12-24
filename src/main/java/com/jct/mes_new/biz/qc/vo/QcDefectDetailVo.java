package com.jct.mes_new.biz.qc.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

@Data
public class QcDefectDetailVo {
    private Long qcDefectId;
    private String discoverName;
    private String judgeName;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private String occurDate;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private String resolveDate;

    private String customerName;
    private String salesManagerId;
    private String volumeTypeCd;
    private String itemTypeCd;
    private String itemTypeName;
    private String defectGb;
    private String defectGbName;
    private String detailType;
    private String defectTypeCd;
    private String defectTypeName;
    private String consultYn;
    private String consultName;
    private String causeDeptName;
    private String causeCompanyName;
    private String itemCd;
    private String itemName;
    private String makeNo;
    private String testNo;
    private String lotNo;
    private String defectContent;
    private String defectCause;
    private String defectAction;
    private String attachFileId;
    private int seq;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private String strDate;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private String endDate;
    private String userId;
    private String code;
    private String codeNm;
    private String imageAction;
    private String type;

}
