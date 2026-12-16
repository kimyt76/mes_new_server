package com.jct.mes_new.biz.qc.vo;

import lombok.Data;

@Data
public class QcDefectCountVo {
    // 동일 품목 / 동일 불량유형
    private int sameItemSameTypeItemCnt;
    private int sameItemSameTypeDefectCnt;

    // 동일 품목 / 모든 불량유형
    private int sameItemAllTypeItemCnt;
    private int sameItemAllTypeDefectCnt;

    // 모든 품목 / 동일 불량유형
    private int allItemSameTypeItemCnt;
    private int allItemSameTypeDefectCnt;
}
