package com.jct.mes_new.biz.qc.service;


import com.jct.mes_new.biz.qc.vo.QcDefectCountVo;
import com.jct.mes_new.biz.qc.vo.QcDefectDetailRequestVo;
import com.jct.mes_new.biz.qc.vo.QcDefectDetailVo;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface QcDefectDetailService {

    List<QcDefectDetailVo> getQcDefectList(QcDefectDetailVo vo);

    List<QcDefectDetailVo> getDefectTCodeList();


    QcDefectDetailRequestVo getQcDefectDetailInfo(Long qcDefectId);

    byte[] defectDetailDownloadExcel(QcDefectDetailVo vo);

    QcDefectCountVo getQcDefectCount(QcDefectDetailVo vo);

    void deleteDefect(Long qcDefectId);

    void saveQcDefectDetailInfo(QcDefectDetailRequestVo vo, MultipartFile file, List<MultipartFile> fileList);
}
