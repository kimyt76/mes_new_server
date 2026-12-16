package com.jct.mes_new.biz.qc.vo;

import com.jct.mes_new.biz.common.vo.FileVo;
import lombok.Data;

@Data
public class QcDefectDetailRequestVo {
    private QcDefectDetailVo qcDefectDetail;
    private FileVo file;
    private QcDefectCountVo defectCount;
}
