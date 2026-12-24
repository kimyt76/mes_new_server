package com.jct.mes_new.biz.qc.vo;

import com.jct.mes_new.biz.common.vo.FileVo;
import lombok.Data;

import java.util.List;

@Data
public class QcDefectDetailRequestVo {
    private QcDefectDetailVo qcDefectDetail;
    private List<FileVo> fileList;
    private FileVo file;
    private QcDefectCountVo defectCount;
    // 삭제 대상 첨부파일 SEQ
    private List<Integer> deleteFileSeqs;
}
