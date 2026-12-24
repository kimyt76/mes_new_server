package com.jct.mes_new.biz.qc.mapper;

import com.jct.mes_new.biz.qc.vo.QcDefectCountVo;
import com.jct.mes_new.biz.qc.vo.QcDefectDetailRequestVo;
import com.jct.mes_new.biz.qc.vo.QcDefectDetailVo;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface QcDefectDetailMapper {


    List<QcDefectDetailVo> getQcDefectList(QcDefectDetailVo vo);

    List<QcDefectDetailVo> getDefectTCodeList();

    void insertQcDefectDetailInfo(QcDefectDetailVo vo);

    void updateQcDefectDetailInfo(QcDefectDetailVo vo);

    QcDefectDetailVo getQcDefectDetailInfo(Long qcDefectId);

    QcDefectCountVo getQcDefectCount(String itemCd, String defectTypeCd);

    void deleteDefect(Long qcDefectId);
}
