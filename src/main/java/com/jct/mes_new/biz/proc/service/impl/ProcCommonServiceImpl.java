package com.jct.mes_new.biz.proc.service.impl;

import com.jct.mes_new.biz.base.mapper.ItemMapper;
import com.jct.mes_new.biz.base.vo.ItemVo;
import com.jct.mes_new.biz.common.vo.SearchCommonVo;
import com.jct.mes_new.biz.proc.mapper.ProcCommonMapper;
import com.jct.mes_new.biz.proc.mapper.ProcWeighMapper;
import com.jct.mes_new.biz.proc.service.ProcCommonService;
import com.jct.mes_new.biz.proc.vo.*;
import com.jct.mes_new.biz.purchase.mapper.TranMapper;
import com.jct.mes_new.biz.purchase.vo.TranItemVo;
import com.jct.mes_new.biz.qc.mapper.ItemTestMapper;
import com.jct.mes_new.biz.qc.mapper.ProcTestTypeMapper;
import com.jct.mes_new.biz.qc.mapper.QcTestMapper;
import com.jct.mes_new.biz.qc.vo.ItemTestVo;
import com.jct.mes_new.biz.qc.vo.ProcTestTypeVo;
import com.jct.mes_new.biz.qc.vo.QcProcTestVo;
import com.jct.mes_new.biz.qc.vo.QcTestVo;
import com.jct.mes_new.biz.work.mapper.WorkOrderMapper;
import com.jct.mes_new.biz.work.vo.WorkOrderInfoVo;
import com.jct.mes_new.config.common.UserUtil;
import com.jct.mes_new.config.common.exception.BusinessException;
import com.jct.mes_new.config.common.exception.ErrorCode;
import com.jct.mes_new.config.util.ExcelStyleUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.jfree.util.Log;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
@Service
public class ProcCommonServiceImpl implements ProcCommonService {

    private final ProcCommonMapper procCommonMapper;
    private final ItemMapper itemMapper;
    private final WorkOrderMapper workOrderMapper;
    private final QcTestMapper qcTestMapper;
    private final ItemTestMapper itemTestMapper;
    private final TranMapper tranMapper;


    /**
     * 공정 메인 리스트 조회 (공통)
     * @param vo
     * @return
     */
    public List<WorkOrderInfoVo> getProcList(ProcSearchVo vo){
        return procCommonMapper.getProcList(vo);
    }

    public List<ProcCommonVo> getWorkerList(ProcCommonVo vo){
        return procCommonMapper.getWorkerList(vo.getAreaCd(), vo.getProcCd());
    }
    public List<ProcCommonVo> getBagWeightList(){
        return procCommonMapper.getBagWeightList();
    }

    public List<ProcCommonVo> getEquipmentList(String storageCd){
        return procCommonMapper.getEquipmentList(storageCd);
    }

    public ProcTestRequestVo getProcTestMethodList(ProcTestVo vo){
        ProcTestRequestVo procTest = new ProcTestRequestVo();
        Long procTestId = vo.getProcTestId();
        String procCd = vo.getProcCd();


        procTest.setWorkOrderInfo( workOrderMapper.getWorkOrderProcInfo(procCd, vo.getWorkProcId()));
        procTest.setProcTest(procCommonMapper.getWorkOrderProc(procTestId));
        procTest.setEquipList(procCommonMapper.getProcTestEquip(procTestId));
        procTest.setProcTest(procCommonMapper.getProcTestMst(procTestId));
        procTest.setWorkerList(procCommonMapper.getProcTestWorker(procTestId));

        int cnt = procCommonMapper.getProcTestMethodCnt(procTestId);

        if ( cnt > 0 ) {
            procTest.setMethodList(procCommonMapper.getProcTestMethod(procTestId));
        }else{
            procTest.setMethodList(procCommonMapper.getProcTestTypeMethod(procCd));
        }

        return procTest;
    }

    /**
     * 작업지시 상태 업데이트
     * @param vo
     * @return
     */
    public String updateProcStatus(ProcCommonVo vo){
        String userId = UserUtil.getUserId();
        vo.setUserId(userId);

        if (procCommonMapper.updateProcStatus(vo) <= 0 ){
            throw new BusinessException(ErrorCode.FAIL_UPDATED);
        }
        procCommonMapper.updateBatchStatus(vo);
        return "수정되었습니다.";
    }

    /**
     * 제조출고 조회
     * @param vo
     * @return
     */
    public List<ProcTranVo> getProcTranList(ProcTranVo vo){
        return procCommonMapper.getProcTranList(vo);
    }

    /**
     * 공정 별 투입량 저장
     * @param vo
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    public Long saveProdInfo(ProcUseRequestVo vo){
        String userId = UserUtil.getUserId();
        ProcUseInfoVo mst = vo.getProdInfo();
        List<ProcUseInfoVo> prodUseList = vo.getProdUseList();
        mst.setUserId(userId);

        //투입자재 정보 등록
        if ( mst.getProdInfoId() == null  ){
            if( procCommonMapper.insertProdInfo(mst) <= 0  ){
                throw new BusinessException(ErrorCode.FAIL_CREATED);
            }
        }else{
            if( procCommonMapper.updateProdInfo(mst) <= 0  ){
                throw new BusinessException(ErrorCode.FAIL_UPDATED);
            }
        }

        //투입량 저장
        for (ProcUseInfoVo prodUseInfo : prodUseList){
            prodUseInfo.setProdInfoId(mst.getProdInfoId());
            prodUseInfo.setUserId(userId);

            if ( prodUseInfo.getProdUseId() == null  ){
                if ( procCommonMapper.insertProdUseInfo(prodUseInfo) <= 0 ){
                    throw new BusinessException(ErrorCode.FAIL_CREATED);
                }
            }else{
                if ( procCommonMapper.updateProdUseInfo(prodUseInfo) <= 0 ){
                    throw new BusinessException(ErrorCode.FAIL_CREATED);
                }
            }
        }

        return mst.getProdInfoId();
    }

    public WorkRecordVo getWorkRecordInfo(Long workRecordId){
        return procCommonMapper.getWorkRecordInfo(workRecordId);
    }

    /**
     * 작업수행정보 등록
     * @param recordList
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    public String saveWorkRecordInfo(List<WorkRecordVo> recordList) {

        // 작업수행정보 확인
        if (recordList == null || recordList.isEmpty()
                || recordList.get(0) == null) {
            throw new BusinessException(ErrorCode.FAIL_UPDATED);
        }

        String userId = UserUtil.getUserId();
        Long workProcId = recordList.get(0).getWorkProcId();

        if (workProcId == null || workProcId <= 0) {
            throw new BusinessException(ErrorCode.FAIL_UPDATED);
        }

        BigDecimal prodYield = BigDecimal.ZERO.setScale(2);
        BigDecimal useQty = BigDecimal.ZERO;
        BigDecimal prodQty = BigDecimal.ZERO;

        // 작업지시 공정정보 조회
        WorkOrderInfoVo workOrderInfoVo = workOrderMapper.getWorkOrderProcInfo("", workProcId);

        if (workOrderInfoVo == null) {
            throw new BusinessException(ErrorCode.FAIL_UPDATED);
        }

        for (WorkRecordVo record : recordList) {
            // 동일한 작업공정인지 확인
            if (record == null || !workProcId.equals(record.getWorkProcId())) {
                throw new BusinessException(ErrorCode.FAIL_UPDATED);
            }

            record.setUserId(userId);

            if (record.getWorkRecordId() == null || record.getWorkRecordId() <= 0) {
                if (procCommonMapper.insertWorkRecordInfo(record) <= 0) {
                    throw new BusinessException(ErrorCode.FAIL_CREATED);
                }
            } else {
                if (procCommonMapper.updateWorkRecordInfo(record) <= 0) {
                    throw new BusinessException(ErrorCode.FAIL_UPDATED);
                }
            }
            // 사용량 합계 (null 방지)
            useQty = useQty.add(
                    record.getUseQty() == null
                            ? BigDecimal.ZERO
                            : record.getUseQty()
            );
            // 생산량 합계 (null 방지)
            prodQty = prodQty.add(
                    record.getProdQty() == null
                            ? BigDecimal.ZERO
                            : record.getProdQty()
            );
        }

        String procCd = workOrderInfoVo.getProcCd();
        String itemCd = workOrderInfoVo.getItemCd();

        // 수율 계산 기준 수량
        BigDecimal baseQty = BigDecimal.ZERO;

        if ("PRC003".equals(procCd)) {
            // 코팅 : 지시량 기준
            baseQty = workOrderInfoVo.getOrderQty();
        } else if ("PRC004".equals(procCd)) {
            // 충전 : 사용량 기준
            baseQty = useQty;
            // JAB 품목은 사용량의 1/2 적용
            if (itemCd != null && itemCd.startsWith("JAB")) {
                baseQty = useQty.divide(BigDecimal.valueOf(2));
            }

        } else if ("PRC005".equals(procCd)) {
            // 포장 : 사용량 기준
            baseQty = useQty;
        }
        // 생산수율 계산 (null 및 0으로 나누는 오류 방지)
        if (baseQty != null && baseQty.compareTo(BigDecimal.ZERO) != 0) {
            prodYield = prodQty
                    .divide(baseQty, 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);
        }
        // 공정정보 설정
        workOrderInfoVo.setWorkProcId(workProcId);
        workOrderInfoVo.setUseQty(useQty);
        workOrderInfoVo.setProdQty(prodQty);
        workOrderInfoVo.setProdYield(prodYield);
        workOrderInfoVo.setUserId(userId);

        // 공정 생산량, 사용량 및 수율 업데이트
        if (procCommonMapper.updateProdUseQty(workOrderInfoVo) <= 0) {
            throw new BusinessException(ErrorCode.FAIL_UPDATED);
        }

        return "저장되었습니다.";
    }

    /**
     *  사용량 입력 조회
     * @param prodInfoId
     * @return
     */
    public List<ProcUseInfoVo> getProdUseList(Long prodInfoId){
        return procCommonMapper.getProdUseList(prodInfoId);
    }

    public ProcProdInfoVo getProcProdInfo(ProcCommonVo vo){
        ProcProdInfoVo info = new ProcProdInfoVo();

        info.setItemInfo(itemMapper.getItemInfo(vo.getItemCd()));

        int cnt = procCommonMapper.getProdInfoCnt(vo.getWorkProcId());

        if ( cnt > 0 ) {
            info.setProdList(procCommonMapper.getProdListNoBom(vo.getWorkProcId()));
        }else{
            info.setProdList(procCommonMapper.getProdList(vo.getProcCd(), vo.getWorkProcId()));
        }
        info.setWorkOrderProcInfo(workOrderMapper.getWorkOrderProcInfo(vo.getProcCd(), vo.getWorkProcId()) );
        info.setWorkRecordList(procCommonMapper.getWorkRecordList(vo.getWorkProcId()) );

        return info;
    }

    public String deleteWorkRecode(Long workRecordId){
        procCommonMapper.deleteWorkRecode(workRecordId);

        return "저장했습니다.";
    }
    /**
     * 공정별 자재이동요청
     * @param ids
     * @return
     */
    public List<ProcItemVo> getProcItemList(List<Long> ids){
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        return procCommonMapper.getProcItemList(ids);
    }

    public int getProcStartCnt(WorkOrderInfoVo vo){
        String procCd = vo.getProcCd();
        Long workProcId = vo.getWorkProcId();

        int cntRes = procCommonMapper.getProcStartCnt(procCd, workProcId);

        return cntRes;
    }



    public WorkOrderInfoVo getProcMemo(Long workProcId){
        String procCd = "";
        return workOrderMapper.getWorkOrderProcInfo(procCd, workProcId);
    }

    public String updateProcMemo(ProcCommonVo vo){
        String userId = UserUtil.getUserId();
        vo.setUserId(userId);

        if ( procCommonMapper.updateProcEtc(vo) <= 0 ) {
            throw new BusinessException(ErrorCode.FAIL_UPDATED);
        }

        return "저장했습니다.";
    }

    public WorkOrderInfoVo getStatusEndCheck(Long workProcId){
        return procCommonMapper.getStatusEndCheck(workProcId);
    }

    public void updateReworkInfo(WorkOrderInfoVo vo) {
        String userId = UserUtil.getUserId();

        //생산재고, 품질테스트, 시험번호 수량 수정
        TranItemVo tranItemVo = new TranItemVo();
        QcTestVo qcTestVo = new QcTestVo();
        ItemTestVo itemTestVo = new ItemTestVo();

        TranItemVo tranItemVo2 = new TranItemVo();
        //생산한 재고 수량 업데이트
        Long inTranId = vo.getInTranId();
        if ( inTranId != null ) {
            tranItemVo.setTranId(inTranId);
            tranItemVo.setUserId(userId);
            tranItemVo.setQty(vo.getProdQty());
            tranItemVo.setTestNo(vo.getTestNo());
            tranMapper.updateTranItemQty(tranItemVo);

            if ("PRC003".equals(vo.getProcCd()) || "PRC004".equals(vo.getProcCd())  ) {
                //품질유형 수량에 업데이트 testNo
                qcTestVo.setReqQty(vo.getProdQty());
                qcTestVo.setUserId(userId);
                qcTestVo.setTestNo(vo.getTestNo());
                qcTestMapper.updateQcTestQty(qcTestVo);
            }

            //시험번호 수량에 업데이트
            itemTestVo.setTestNo(vo.getTestNo());
            itemTestVo.setQty(vo.getProdQty());
            itemTestVo.setUserId(userId);
            int cnt = itemTestMapper.updateQty(vo.getTestNo(), vo.getProdQty(), userId);
        }
        //제조출고한 재고 수량 업데이트
        List<ProcUseInfoVo> useList = procCommonMapper.getProdUseWorkProcIdList(vo.getWorkProcId());
        if (!useList.isEmpty()) {
            for(ProcUseInfoVo useInfo : useList){
                tranItemVo2.setUserId(userId);
                tranItemVo2.setQty(useInfo.getUseQty());
                tranItemVo2.setTestNo(useInfo.getTestNo());
                tranItemVo2.setTranId(vo.getOutTranId());
                //tranItemVo2.setItemName(useInfo.getItemName());
                //tranItemVo2.setLotNo(useInfo.getLotNo());
                tranMapper.updateTranItemQty(tranItemVo2);
            }
        }
        vo.setTranYn("Y");
        procCommonMapper.updateProcCompleteTranYn(vo);
    }


    /**
     *  공정별 기록서 다운로드 (코팅, 충전, 포장)
     * @param vo
     * @return
     */
    public byte[] downloadRecord(ProcCommonVo vo){
        ProcCommonVo comVo = new ProcCommonVo();
        comVo.setWorkProcId(vo.getWorkProcId());
        comVo.setProcCd(vo.getProcCd());
        comVo.setItemCd(vo.getItemCd());
        ProcProdInfoVo prodInfo = this.getProcProdInfo(comVo);

        WorkOrderInfoVo workInfo = prodInfo.getWorkOrderProcInfo();
        ItemVo itemInfo = prodInfo.getItemInfo();
        List<ProcUseInfoVo> prodList = prodInfo.getProdList();
        List<WorkRecordVo> workRecordList = prodInfo.getWorkRecordList();
        Boolean isCoating = "PRC003".equals(vo.getProcCd());

        try {
            InputStream excelStream = getClass().getResourceAsStream(getTemplatePathByProcCd(vo.getProcCd()));
            Workbook workbook = ExcelStyleUtil.createWorkbook(excelStream);
            Sheet sheet = workbook.getSheet("Sheet1");

            /** 타이틀 part **/
            ExcelStyleUtil.getCellRef(sheet, "H3").setCellValue(itemInfo.getItemName()); //품목명
            ExcelStyleUtil.getCellRef(sheet, "AU1").setCellValue(itemInfo.getItemCd());  //품목코드

            /** 작업정보 그리드 part **/
            //고객사 : F6
            ExcelStyleUtil.getCellRef(sheet, "F6").setCellValue(workInfo.getClientName());
            //제품타입 : S6
            ExcelStyleUtil.getCellRef(sheet, "S6").setCellValue(itemInfo.getProdType());
            //작업일자 : AF6
            String orderDateFormat = workInfo.getProdDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            ExcelStyleUtil.getCellRef(sheet, "AF6").setCellValue(orderDateFormat);
            //작업지시량 : AS6
            double orderQty = (workInfo.getOrderQty() != null )? workInfo.getOrderQty().doubleValue() : 0;
            ExcelStyleUtil.getCellRef(sheet, "AS6").setCellValue(orderQty);
            //제조번호 : F7
            ExcelStyleUtil.getCellRef(sheet, "F7").setCellValue(workInfo.getMakeNo());
            //제조량 : S7
            double producedQty = (workInfo.getMakeQty() != null )? workInfo.getMakeQty().doubleValue() : 0;
            ExcelStyleUtil.getCellRef(sheet, "S7").setCellValue(producedQty);
            // 작업처 : F8
            ExcelStyleUtil.getCellRef(sheet, "F8").setCellValue(workInfo.getStorageName());
            // 작업공정도 : F9
            ExcelStyleUtil.getCellRef(sheet, "F9").setCellValue(itemInfo.getWorkFlow());
            // 특이사항 : 코팅일경우 AF9, 충전 포장일 경우 AP7
            String noteCell = (isCoating)?"AF9" : "AP7";
            ExcelStyleUtil.getCellRef(sheet, noteCell).setCellValue(workInfo.getEtc());

            //코팅공정 공유 표시값.
            if (isCoating){
                //폭너비(mm) 및 겔 Sheet 적층 수 BB7, BC7, BB8
                double sheetLength = (itemInfo.getSheetLength() != null)? itemInfo.getSheetLength().doubleValue() : 0;
                double sheetWidth = (itemInfo.getSheetWidth() != null)? itemInfo.getSheetWidth().doubleValue() : 0;

                String sheetStacking = Optional.ofNullable(itemInfo.getSheetStacking()) .orElse(0) + " Sheet 적층 수";
                ExcelStyleUtil.getCellRef(sheet, "AF7").setCellValue(itemInfo.getSheetSpec());
                ExcelStyleUtil.getCellRef(sheet, "AF8").setCellValue(sheetStacking);
                // 기준무게 (필름제외)
                ExcelStyleUtil.getCellRef(sheet, "AS7").setCellValue(itemInfo.getStdWeight());
                String stdSize = "("+ itemInfo.getStdSize() + ")";
                ExcelStyleUtil.getCellRef(sheet, "AS8").setCellValue(stdSize);
                // 목형 No.
                ExcelStyleUtil.getCellRef(sheet, "S8").setCellValue(itemInfo.getWoodenPattern());
            }//충전, 포장 공정 고유 표시값.
            else {
                //Lot 표기 1열 AD7, 2열 AD8
                String[] lotNoArray = workInfo.getLotNo().split("!!");
                if(lotNoArray.length == 2) { //로트번호가 두줄일 경우
                    ExcelStyleUtil.getCellRef(sheet, "AD7").setCellValue(lotNoArray[0]);
                    ExcelStyleUtil.getCellRef(sheet, "AD8").setCellValue(lotNoArray[1]);
                } else { //로트번호가 한줄일 경우
                    ExcelStyleUtil.getCellRef(sheet, "AD7").setCellValue(workInfo.getLotNo());
                    ExcelStyleUtil.getCellRef(sheet, "AD8").setCellValue("");
                }
                // 표시용량
                ExcelStyleUtil.getCellRef(sheet, "S8").setCellValue(itemInfo.getDisplayCapacity());
            }

            /** 시험번호 그리드 **/
            //시작 row 번호 (범위는  13 ~ 22)
            int rowNo = 13;
            double totalQtySum = 0;
            for ( ProcUseInfoVo matUseEtcView : prodList ) {
                //시험번호 C13
                ExcelStyleUtil.getCellRef(sheet, "C"+rowNo).setCellValue(matUseEtcView.getTestNos());
                //재료명 H13
                ExcelStyleUtil.getCellRef(sheet, "H"+rowNo).setCellValue(matUseEtcView.getMatName());
                //규격 N13
                ExcelStyleUtil.getCellRef(sheet, "N"+rowNo).setCellValue(matUseEtcView.getSpecInfo());
                //성상및특성 T13
                ExcelStyleUtil.getCellRef(sheet, "T"+rowNo).setCellValue(matUseEtcView.getExAppearance());

                //충전, 포장일 경우에만
                if(!isCoating){
                    //단위포장규격
                    ExcelStyleUtil.getCellRef(sheet, "AA"+rowNo).setCellValue(matUseEtcView.getPackingSpecValue());
                    ExcelStyleUtil.getCellRef(sheet, "AD"+rowNo).setCellValue(matUseEtcView.getPackingSpecUnit());
                }

                //예상소요량 AI13
                double reqQty = (matUseEtcView.getReqQty() != null)? matUseEtcView.getReqQty().doubleValue() : 0;
                ExcelStyleUtil.getCellRef(sheet, "AI"+rowNo).setCellValue(reqQty);
                //단위 AL13 AQ13  AU13  AY13
                String unit = matUseEtcView.getUnit();
                ExcelStyleUtil.getCellRef(sheet, "AL"+rowNo).setCellValue(unit);
                ExcelStyleUtil.getCellRef(sheet, "AQ"+rowNo).setCellValue(unit);
                ExcelStyleUtil.getCellRef(sheet, "AU"+rowNo).setCellValue(unit);
                ExcelStyleUtil.getCellRef(sheet, "AY"+rowNo).setCellValue(unit);
                //총사용량 AN13 2021-12-21 사용량 -> 총사용량으로 변경
                totalQtySum = (matUseEtcView.getUseQty() != null)? matUseEtcView.getUseQty().doubleValue() : 0;
                ExcelStyleUtil.getCellRef(sheet, "AN"+rowNo).setCellValue(totalQtySum);
                //원불량 AS13
                double badMatQtySum = (matUseEtcView.getBadQty() != null)? matUseEtcView.getBadQty().doubleValue() : 0;
                ExcelStyleUtil.getCellRef(sheet, "AS"+rowNo).setCellValue(badMatQtySum);
                //작업불량  AW13
                double badWorkQtySum = (matUseEtcView.getWorkBadQty() != null)? matUseEtcView.getWorkBadQty().doubleValue() : 0;
                ExcelStyleUtil.getCellRef(sheet, "AW"+rowNo).setCellValue(badWorkQtySum);
                rowNo++;
            }

            /** 작업시간 그리드 **/
            // 3건 이하는 그리드에 표시, 그 이상일 경우는 공백으로 표시.
            int recordSize = workRecordList.size();
            if(recordSize > 0) {
                int timeRowNo = 26; //26 ~ 28
                for ( WorkRecordVo prodRecord : workRecordList ) {
                    //일자  A26  mm월dd형식
                    String recordDateFormat = prodRecord.getWorkDate().format(DateTimeFormatter.ofPattern("MM월dd일"));
                    ExcelStyleUtil.getCellRef(sheet, "A" + timeRowNo).setCellValue(recordDateFormat);
                    //작업시작 ~ 작업종료  00:00형식 시작시간 : D26  종료시간: J26
                    ExcelStyleUtil.getCellRef(sheet, "D" + timeRowNo).setCellValue(prodRecord.getWorkStartTime().toString());
                    ExcelStyleUtil.getCellRef(sheet, "J" + timeRowNo).setCellValue(prodRecord.getWorkEndTime().toString());
                    //작업인원 O26
                    ExcelStyleUtil.getCellRef(sheet, "O" + timeRowNo).setCellValue(prodRecord.getWorkerCnt());
                    //반제품사용량(벌크제품, 포장품 사용량) R26
                    double inputQty = (prodRecord.getUseQty() != null)? prodRecord.getUseQty().doubleValue() : 0;
                    ExcelStyleUtil.getCellRef(sheet, "R" + timeRowNo).setCellValue(inputQty);
                    //코팅수량(충전, 포장 수량) V26
                    double prodQty = (prodRecord.getProdQty() != null)? prodRecord.getProdQty().doubleValue() : 0;
                    ExcelStyleUtil.getCellRef(sheet, "V" + timeRowNo).setCellValue(prodQty);

                    if(timeRowNo == 28) break;
                    timeRowNo++;
                }
            }

            /** 수율 그리드 **/
            //수율( + 계산식 + ) Z24
            ExcelStyleUtil.getCellRef(sheet, "Z24").setCellValue(itemInfo.getDisplayYield());
            // lot수율    기준 00% 이상  AE25
            double stdYield = (itemInfo.getStdYield() != null)? itemInfo.getStdYield().doubleValue() : 0;
            ExcelStyleUtil.getCellRef(sheet, "AE25").setCellValue(stdYield);
            // 총사용량  AE26
            double matUseQty = (workInfo.getUseQty() != null)? workInfo.getUseQty().doubleValue() : 0;
            ExcelStyleUtil.getCellRef(sheet, "AE26").setCellValue(matUseQty);
            // 생산수량  AE27
            double prodQty = (workInfo.getProdQty() != null)? workInfo.getProdQty().doubleValue() : 0;
            ExcelStyleUtil.getCellRef(sheet, "AE27").setCellValue(prodQty);
            // 생산수율  AE28
            double yieldRate = (workInfo.getProdYield() != null)? workInfo.getProdYield().doubleValue() : 0;
            ExcelStyleUtil.getCellRef(sheet, "AE28").setCellValue(yieldRate);

            /** byte[] 변환 */
            return ExcelStyleUtil.toByteArray(workbook);

        }catch(Exception e){
            e.printStackTrace();
            throw new BusinessException("엑셀파일 생성중 에러발생!");
        }
    }

    public String getTemplatePathByProcCd (String procCd) {
        String templatePath = "";
        //각 공정에 해당하는 양식 설정
        switch (procCd) {
            case "PRC003":
                templatePath = "/excel/coating_template.xlsx"; break;
            case "PRC004":
                templatePath = "/excel/charging_template.xlsx"; break;
            case "PRC005":
                templatePath = "/excel/packing_template.xlsx"; break;
            default:
                break;
        }
        return templatePath;
    }











}
