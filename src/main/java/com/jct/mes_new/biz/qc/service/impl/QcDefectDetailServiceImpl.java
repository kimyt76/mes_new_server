package com.jct.mes_new.biz.qc.service.impl;

import com.jct.mes_new.biz.common.mapper.FileHandlerMapper;
import com.jct.mes_new.biz.common.vo.FileVo;
import com.jct.mes_new.biz.qc.mapper.QcDefectDetailMapper;
import com.jct.mes_new.biz.qc.service.QcDefectDetailService;
import com.jct.mes_new.biz.qc.vo.QcDefectCountVo;
import com.jct.mes_new.biz.qc.vo.QcDefectDetailRequestVo;
import com.jct.mes_new.biz.qc.vo.QcDefectDetailVo;
import com.jct.mes_new.config.common.FileUpload;
import com.jct.mes_new.config.common.UserUtil;
import com.jct.mes_new.config.common.exception.BusinessException;
import com.jct.mes_new.config.common.exception.ErrorCode;
import com.jct.mes_new.config.util.ExcelStyleUtil;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.util.Units;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RequiredArgsConstructor
@Service
public class QcDefectDetailServiceImpl implements QcDefectDetailService {

        private final QcDefectDetailMapper qcDefectDetailMapper;
        private final FileHandlerMapper fileHandlerMapper;

        public List<QcDefectDetailVo> getDefectTCodeList(){
                return qcDefectDetailMapper.getDefectTCodeList();
        }
        public List<QcDefectDetailVo> getQcDefectList(QcDefectDetailVo vo){
                return qcDefectDetailMapper.getQcDefectList(vo);
        }

        public QcDefectCountVo getQcDefectCount(QcDefectDetailVo vo){
                return qcDefectDetailMapper.getQcDefectCount(vo.getItemCd(), vo.getDefectTypeCd());
        }


        public QcDefectDetailRequestVo getQcDefectDetailInfo(Long qcDefectId){
                QcDefectDetailRequestVo req = new QcDefectDetailRequestVo();

                QcDefectDetailVo mst = qcDefectDetailMapper.getQcDefectDetailInfo(qcDefectId);

                req.setQcDefectDetail(mst);;
                req.setFileList( fileHandlerMapper.getAttachFileList(mst.getAttachFileId())  );

                //여기다가 카운트 넣기
                // 불량 빈도수 조회
                QcDefectCountVo defectCount = qcDefectDetailMapper.getQcDefectCount(mst.getItemCd(), mst.getDefectTypeCd());

                req.setDefectCount(defectCount);

                return req;
        }


        @Transactional(rollbackFor = Exception.class)
        public void saveQcDefectDetailInfo(QcDefectDetailRequestVo vo, MultipartFile file, List<MultipartFile> fileList) {
                String userId = UserUtil.getUserId();
                QcDefectDetailVo mst = vo.getQcDefectDetail();
                List<Integer> deleteFileSeqs = vo.getDeleteFileSeqs();

                mst.setUserId(userId);

                String imageAction = mst.getImageAction() == null
                        ? "KEEP"
                        : mst.getImageAction();

                // ============================
                // 1. 이미지 처리 구분 검증
                // ============================
                if (!Set.of("KEEP", "SAVE", "DELETE").contains(imageAction)) {
                        throw new IllegalArgumentException("잘못된 이미지 처리 구분입니다.");
                }

                // 대표 이미지 검증
                if ("SAVE".equals(imageAction)) {
                        if (file == null || file.isEmpty()) {
                                throw new IllegalArgumentException("등록할 이미지가 없습니다.");
                        }
                        validateImage(file);
                }

                // 추가 첨부파일 검증
                if (fileList != null) {
                        for (MultipartFile attachFile : fileList) {
                                if (attachFile == null || attachFile.isEmpty()) {
                                        throw new IllegalArgumentException("등록할 첨부파일이 없습니다.");
                                }
                        }
                }

                // 삭제 대상 SEQ 검증
                if (deleteFileSeqs != null) {
                        for (Integer seq : deleteFileSeqs) {
                                if (seq == null || seq < 2) {
                                        throw new IllegalArgumentException("잘못된 첨부파일 삭제 번호입니다.");
                                }
                        }
                }

                // ============================
                // 2. 기존 첨부파일 ID 조회
                // ============================
                String oldAttachFileId = null;

                if (mst.getQcDefectId() != null) {
                        QcDefectDetailVo oldInfo = qcDefectDetailMapper.getQcDefectDetailInfo(mst.getQcDefectId());

                        if (oldInfo == null) {
                                throw new IllegalArgumentException("등록된 불량정보가 없습니다.");
                        }
                        oldAttachFileId = oldInfo.getAttachFileId();
                }

                // 기존 첨부파일 ID 유지
                String attachFileId = oldAttachFileId;
                // ============================
                // 3. 기존 첨부파일 최대 SEQ 조회
                // ============================
                int maxSeq = 1;

                if (attachFileId != null) {
                        Integer oldMaxSeq = fileHandlerMapper.nextSeq(attachFileId);

                        if (oldMaxSeq != null) {
                                maxSeq = Math.max(oldMaxSeq, 1);
                        }
                }
                // ============================
                // 4. 대표 이미지 처리 (SEQ = 1)
                // ============================
                switch (imageAction) {
                        case "SAVE":

                                // 대표 이미지 업로드
                                List<FileVo> imageVoList =
                                        FileUpload.multiFileUpload(List.of(file));

                                if (imageVoList == null || imageVoList.size() != 1) {
                                        throw new BusinessException(ErrorCode.FAIL_CREATED);
                                }

                                FileVo imageVo = imageVoList.get(0);

                                // 기존 첨부파일 ID가 없는 경우에만 신규 ID 사용
                                if (attachFileId == null) {
                                        attachFileId = imageVo.getAttachFileId();
                                }

                                // 대표 이미지 SEQ는 항상 1
                                imageVo.setAttachFileId(attachFileId);
                                imageVo.setSeq(1);
                                imageVo.setUserId(userId);

                                // 기존 대표 이미지 변경
                                if (fileHandlerMapper.updateFile(imageVo) == 0) {

                                        // 기존 대표 이미지가 없으면 신규 등록
                                        if (!fileHandlerMapper.saveFile(imageVo)) {
                                                throw new BusinessException(ErrorCode.FAIL_CREATED);
                                        }
                                }

                                break;
                        case "DELETE":
                                // 대표 이미지(SEQ = 1)만 삭제
                                if (attachFileId != null) {
                                        fileHandlerMapper.deleteFile(attachFileId, 1);
                                }
                                break;
                        case "KEEP":
                                // 기존 대표 이미지 유지
                                break;
                }

                // ============================
                // 5. 기존 추가 첨부파일 삭제
                // ============================
                if (oldAttachFileId != null && deleteFileSeqs != null) {
                        // 중복 SEQ 제거 후 삭제
                        for (Integer seq : new HashSet<>(deleteFileSeqs)) {
                                fileHandlerMapper.deleteFile(oldAttachFileId, seq);
                        }
                }

                // ============================
                // 6. 추가 첨부파일 등록 (SEQ >= 2)
                // ============================
                if (fileList != null && !fileList.isEmpty()) {
                        List<FileVo> fileVoList = FileUpload.multiFileUpload(fileList);

                        if (fileVoList == null
                                || fileVoList.size() != fileList.size()) {
                                throw new BusinessException(ErrorCode.FAIL_CREATED);
                        }

                        // 대표 이미지 없이 추가 파일만 등록하는 경우
                        if (attachFileId == null) {
                                attachFileId = fileVoList.get(0).getAttachFileId();
                        }

                        // 기존 최대 SEQ 다음부터 등록
                        for (FileVo fileVo : fileVoList) {
                                fileVo.setAttachFileId(attachFileId);
                                fileVo.setSeq(++maxSeq);
                                fileVo.setUserId(userId);

                                // 첨부파일 정보 DB 저장
                                if (!fileHandlerMapper.saveFile(fileVo)) {
                                        throw new BusinessException(ErrorCode.FAIL_CREATED);
                                }
                        }
                }
                // ============================
                // 7. 최종 첨부파일 존재 여부 확인
                // ============================
                if (attachFileId != null) {
                        Integer remainMaxSeq = fileHandlerMapper.nextSeq(attachFileId);
                        // 대표 이미지 및 추가 첨부파일이 모두 없는 경우
                        if (remainMaxSeq == null) {
                                attachFileId = null;
                        }
                }

                // 최종 첨부파일 ID 설정
                mst.setAttachFileId(attachFileId);
                // ============================
                // 8. 불량등록 정보 저장
                // ============================
                if (mst.getQcDefectId() == null) {
                        // 신규 등록
                        qcDefectDetailMapper.insertQcDefectDetailInfo(mst);
                } else {
                        // 기존 정보 수정
                        qcDefectDetailMapper.updateQcDefectDetailInfo(mst);
                }
        }

        private void validateImage(MultipartFile file) {
                // 최대 10MB
                final long MAX_FILE_SIZE = 10L * 1024 * 1024;
                if (file.getSize() > MAX_FILE_SIZE) {
                        throw new IllegalArgumentException("사진은 10MB 이하만 등록할 수 있습니다.");
                }

                String contentType = file.getContentType();

                if (contentType == null || !contentType.startsWith("image/")) {
                        throw new IllegalArgumentException("이미지 파일만 등록할 수 있습니다.");
                }
        }

        public void deleteDefect(Long qcDefectId){
                qcDefectDetailMapper.deleteDefect(qcDefectId);
        }

        public byte[] defectDetailDownloadExcel(QcDefectDetailVo vo) {
                QcDefectDetailRequestVo req = this.getQcDefectDetailInfo(vo.getQcDefectId());

                if (req == null || req.getQcDefectDetail() == null) {
                        throw new IllegalArgumentException(
                                "등록된 불량정보가 없습니다."
                        );
                }

                String type = vo.getType();

                String templatePath = switch (type) {
                        case "D" -> "/excel/daily_quality_issues.xlsx";
                        case "S" -> "/excel/scar.xlsx";
                        default -> throw new IllegalArgumentException(
                                "잘못된 엑셀 출력 구분입니다."
                        );
                };

                try (
                        InputStream excelStream =
                                getClass().getResourceAsStream(templatePath)
                ) {

                        if (excelStream == null) {
                                throw new IllegalStateException("엑셀 양식 파일이 없습니다.");
                        }

                        try (
                                Workbook workbook =
                                        ExcelStyleUtil.createWorkbook(excelStream)
                        ) {

                                Sheet sheet = workbook.getSheetAt(0);

                                if ("D".equals(type)) {
                                        // 일일 품질 이슈 보고서
                                        writeDailyQualityIssues(workbook, sheet, req);
                                } else if ("S".equals(type)) {
                                        // 부적합 통보 및 시정조치 요구서
                                        writeScar(workbook, sheet, req);
                                }

                                return ExcelStyleUtil.toByteArray(workbook);
                        }
                } catch (Exception e) {
                        throw new IllegalStateException(
                                "불량정보 엑셀 생성 중 오류가 발생했습니다.", e
                        );
                }
        }

        private void writeDailyQualityIssues(Workbook workbook, Sheet sheet, QcDefectDetailRequestVo req) throws IOException {
                QcDefectDetailVo mst = req.getQcDefectDetail();
                QcDefectCountVo cnt = req.getDefectCount();
                List<FileVo> fileList = req.getFileList();
                // ============================
                // 기본 정보
                // ============================
                // 제목
                ExcelStyleUtil.getCellRef(sheet, "B4").setCellValue(nvl(mst.getDefectGbName()) + " 불량 발생");
                // 작성일자
                ExcelStyleUtil.getCellRef(sheet, "F4").setCellValue(LocalDate.now(ZoneId.of("Asia/Seoul")).format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                // 품목
                ExcelStyleUtil.getCellRef(sheet, "B5").setCellValue(nvl(mst.getItemName()));
                // 불량유형
                ExcelStyleUtil.getCellRef(sheet, "F5").setCellValue(nvl(mst.getDefectTypeName()));
                // 업체명
                ExcelStyleUtil.getCellRef(sheet, "B7").setCellValue(nvl(mst.getCustomerName()));
                // 영업담당자
                ExcelStyleUtil.getCellRef(sheet, "B8").setCellValue(nvl(mst.getSalesManagerId()));
                // 문제유발부서
                ExcelStyleUtil.getCellRef(sheet, "B9").setCellValue(nvl(mst.getCauseDeptName()));
                // 문제유발인
                // 해당 VO 필드가 추가되면 적용
                ExcelStyleUtil.getCellRef(sheet, "D9").setCellValue("");
                // 문제유발업체
                ExcelStyleUtil.getCellRef(sheet, "F9").setCellValue(nvl(mst.getCauseCompanyName()));

                // ============================
                // 불량 상세 정보
                // ============================
                // 불량내용
                //ExcelStyleUtil.getCellRef(sheet, "B11").setCellValue(nvl(mst.getDefectContent()));
                Cell cell = ExcelStyleUtil.getCellRef(sheet, "B10");
                cell.setCellValue(nvl(mst.getDefectContent()));
                CellStyle style = sheet.getWorkbook().createCellStyle();
                style.cloneStyleFrom(cell.getCellStyle());
                style.setAlignment(HorizontalAlignment.LEFT);
                cell.setCellStyle(style);

                // 불량원인
                //ExcelStyleUtil.getCellRef(sheet, "B18").setCellValue(nvl(mst.getDefectCause()));
                Cell cellB18 = ExcelStyleUtil.getCellRef(sheet, "B17");
                cellB18.setCellValue(nvl(mst.getDefectCause()));

                CellStyle styleB18 = sheet.getWorkbook().createCellStyle();
                styleB18.cloneStyleFrom(cellB18.getCellStyle());
                styleB18.setAlignment(HorizontalAlignment.LEFT);
                cellB18.setCellStyle(styleB18);

                // 불량조치
                //ExcelStyleUtil.getCellRef(sheet, "B21").setCellValue(nvl(mst.getDefectAction()));
                Cell cellB21 = ExcelStyleUtil.getCellRef(sheet, "B20");
                cellB21.setCellValue(nvl(mst.getDefectAction()));

                CellStyle styleB21 = sheet.getWorkbook().createCellStyle();
                styleB21.cloneStyleFrom(cellB21.getCellStyle());
                styleB21.setAlignment(HorizontalAlignment.LEFT);
                cellB21.setCellStyle(styleB21);

                // 발견자
                ExcelStyleUtil.getCellRef(sheet, "B13").setCellValue(nvl(mst.getDiscoverName()));
                // 발생일
                ExcelStyleUtil.getCellRef(sheet, "B14").setCellValue(nvl(mst.getOccurDate()));
                // 판정자
                ExcelStyleUtil.getCellRef(sheet, "B15").setCellValue(nvl(mst.getJudgeName()));
                // 해결일
                ExcelStyleUtil.getCellRef(sheet, "B16").setCellValue(nvl(mst.getResolveDate()));
                // 불량원인
                //ExcelStyleUtil.getCellRef(sheet, "B18").setCellValue(nvl(mst.getDefectCause()));
                // 불량조치
                //ExcelStyleUtil.getCellRef(sheet, "B21").setCellValue(nvl(mst.getDefectAction()));

                // ============================
                // 불량 빈도수
                // ============================
                if (cnt != null) {
                        // 동일 제품에서 발생한 동일 유형의 불량 빈도수
                        ExcelStyleUtil.getCellRef(sheet, "E23")
                                .setCellValue(
                                        formatDefectCount(
                                                cnt.getSameItemSameTypeItemCnt(),
                                                cnt.getSameItemSameTypeDefectCnt()
                                        )
                                );

                        // 동일 제품에서 발생한 모든 유형의 불량 빈도수
                        ExcelStyleUtil.getCellRef(sheet, "E24")
                                .setCellValue(
                                        formatDefectCount(
                                                cnt.getSameItemAllTypeItemCnt(),
                                                cnt.getSameItemAllTypeDefectCnt()
                                        )
                                );

                        // 모든 제품에서 발생한 동일 유형의 불량 빈도수
                        ExcelStyleUtil.getCellRef(sheet, "E25")
                                .setCellValue(
                                        formatDefectCount(
                                                cnt.getAllItemSameTypeItemCnt(),
                                                cnt.getAllItemSameTypeDefectCnt()
                                        )
                                );

                } else {
                        ExcelStyleUtil.getCellRef(sheet, "E23").setCellValue(formatDefectCount(0, 0));
                        ExcelStyleUtil.getCellRef(sheet, "E24").setCellValue(formatDefectCount(0, 0));
                        ExcelStyleUtil.getCellRef(sheet, "E25").setCellValue(formatDefectCount(0, 0));
                }
                // ============================
                // 줄바꿈 적용
                // ============================
                setWrapText(workbook, sheet, "B10");
                setWrapText(workbook, sheet, "B17");
                setWrapText(workbook, sheet, "B20");
                setWrapText(workbook, sheet, "B5");

                // ============================
                // 관련사진 : B27 ~ F32
                // ============================
                if (fileList != null && !fileList.isEmpty() ) {
                        insertExcelImage(workbook, sheet, fileList.get(0).getFilePath(), "B26", "F33");
                }
        }

        private void writeScar(Workbook workbook, Sheet sheet, QcDefectDetailRequestVo req) throws IOException {
                QcDefectDetailVo mst = req.getQcDefectDetail();
                List<FileVo> fileList = req.getFileList();

                // ============================
                // 1. 부적합 기본 정보
                // ============================
                // 시험번호
                ExcelStyleUtil.getCellRef(sheet, "B4").setCellValue(nvl(mst.getTestNo()));
                // 발생일자
                ExcelStyleUtil.getCellRef(sheet, "E4").setCellValue(nvl(mst.getOccurDate()));
                // 업체명
                ExcelStyleUtil.getCellRef(sheet, "B5").setCellValue(nvl(mst.getCustomerName()));
                // 품목구분
                ExcelStyleUtil.getCellRef(sheet, "E5").setCellValue(nvl(mst.getItemTypeName()));
                // 품목명
                ExcelStyleUtil.getCellRef(sheet, "B6").setCellValue(nvl(mst.getItemName()));
                // 상세분류
                ExcelStyleUtil.getCellRef(sheet, "E6").setCellValue(nvl(mst.getDetailType()));
                // 불량유형
                ExcelStyleUtil.getCellRef(sheet, "B7").setCellValue(nvl(mst.getDefectTypeName()));
                // LOT번호
                ExcelStyleUtil.getCellRef(sheet, "E7").setCellValue(nvl(mst.getLotNo()));

                // ============================
                // 2. 부적합 상세 내역
                // ============================
                // 불량내용
                //ExcelStyleUtil.getCellRef(sheet, "A11").setCellValue(nvl(mst.getDefectContent()));
                Cell cellA11 = ExcelStyleUtil.getCellRef(sheet, "A11");
                cellA11.setCellValue(nvl(mst.getDefectContent()));

                CellStyle styleA11 = sheet.getWorkbook().createCellStyle();
                styleA11.cloneStyleFrom(cellA11.getCellStyle());
                styleA11.setAlignment(HorizontalAlignment.LEFT);
                cellA11.setCellStyle(styleA11);
                // ============================
                // 3. 시정조치 및 회신 내역
                // ============================
                // 불량원인
//                ExcelStyleUtil.getCellRef(sheet, "A15")
//                        .setCellValue(nvl(mst.getDefectCause()));
//                // 불량조치
//                ExcelStyleUtil.getCellRef(sheet, "A17")
//                        .setCellValue(nvl(mst.getDefectAction()));
                // ============================
                // 줄바꿈 적용
                // ============================
                setWrapText(workbook, sheet, "B6");
                setWrapText(workbook, sheet, "A11");
//                setWrapText(workbook, sheet, "A15");
//                setWrapText(workbook, sheet, "A17");
                // ============================
                // 불량사진 : D11 ~ G11
                // ============================
                if (fileList != null && !fileList.isEmpty() ) {
                        insertExcelImage(workbook, sheet, fileList.get(0).getFilePath(), "D11", "G11");
                }
        }

        private String nvl(Object value) {
                if (value == null) return "";
                if (value instanceof LocalDate date) {
                        return date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                }
                if (value instanceof LocalDateTime dateTime) {
                        return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                }
                return value.toString()
                        .replace("\r\n", "\n")
                        .replace("\r", "\n")
                        .replace("!!", "\n");
        }

        private String formatDefectCount(Number itemCnt, Number defectCnt) {
                long itemCount = itemCnt == null
                        ? 0 : itemCnt.longValue();
                long defectCount = defectCnt == null
                        ? 0 : defectCnt.longValue();
                return String.format(
                        "품목수 : %,d / 불량 : %,d건",
                        itemCount,
                        defectCount
                );
        }

        private void setWrapText(Workbook workbook, Sheet sheet, String cellRef) {
                Cell cell = ExcelStyleUtil.getCellRef(sheet, cellRef);

                if (cell.getCellStyle().getWrapText()) {
                        return;
                }

                CellStyle style = workbook.createCellStyle();

                style.cloneStyleFrom(cell.getCellStyle());
                style.setWrapText(true);

                cell.setCellStyle(style);
        }

        private void insertExcelImage(
                Workbook workbook,
                Sheet sheet,
                String filePath,
                String startCell,
                String endCell
        ) throws IOException {

                // ============================
                // 1. 이미지 파일 조회
                // ============================
                Path path = Paths.get(filePath);
                if (!Files.isRegularFile(path)) {
                        throw new IOException(
                                "첨부된 이미지 파일을 찾을 수 없습니다."
                        );
                }

                BufferedImage image = ImageIO.read(path.toFile());

                if (image == null) {
                        throw new IOException(
                                "지원하지 않는 이미지 형식입니다."
                        );
                }
                // ============================
                // 2. 이미지 PNG 변환
                // ============================
                byte[] imageBytes;
                try (
                        ByteArrayOutputStream out =
                                new ByteArrayOutputStream()
                ) {
                        ImageIO.write(image, "png", out);
                        imageBytes = out.toByteArray();
                }

                int pictureIdx = workbook.addPicture(
                        imageBytes,
                        Workbook.PICTURE_TYPE_PNG
                );

                // ============================
                // 3. 엑셀 셀 주소 변환
                // ============================
                CellReference startRef = new CellReference(startCell);
                CellReference endRef = new CellReference(endCell);

                int startRow = startRef.getRow();
                int endRow = endRef.getRow() + 1;

                int startCol = startRef.getCol();
                int endCol = endRef.getCol() + 1;
                // ============================
                // 4. 이미지 영역 크기 계산
                // ============================
                double areaWidth = 0;
                double areaHeight = 0;

                for (int col = startCol; col < endCol; col++) {
                        areaWidth += getColumnWidthPixels(sheet, col);
                }

                for (int row = startRow; row < endRow; row++) {
                        areaHeight += getRowHeightPixels(sheet, row);
                }

                // 이미지 상하좌우 여백
                double padding = 5;

                double availableWidth = areaWidth - padding * 2;
                double availableHeight = areaHeight - padding * 2;

                if (availableWidth <= 0 || availableHeight <= 0) {
                        throw new IllegalArgumentException("이미지 삽입 영역이 올바르지 않습니다.");
                }

                // ============================
                // 5. 이미지 비율 유지
                // ============================
                double scale = Math.min(
                        availableWidth / image.getWidth(),
                        availableHeight / image.getHeight()
                );

                double imageWidth = image.getWidth() * scale;
                double imageHeight = image.getHeight() * scale;

                // 이미지 가운데 정렬
                double offsetX = (areaWidth - imageWidth) / 2;
                double offsetY = (areaHeight - imageHeight) / 2;

                // ============================
                // 6. 이미지 시작 Column
                // ============================
                int col1 = startCol;
                double dx1 = offsetX;

                while (col1 < endCol - 1
                        && dx1 >= getColumnWidthPixels(sheet, col1)) {
                        dx1 -= getColumnWidthPixels(sheet, col1);
                        col1++;
                }

                // ============================
                // 7. 이미지 종료 Column
                // ============================
                int col2 = startCol;
                double dx2 = offsetX + imageWidth;

                while (col2 < endCol - 1
                        && dx2 >= getColumnWidthPixels(sheet, col2)) {
                        dx2 -= getColumnWidthPixels(sheet, col2);
                        col2++;
                }

                // ============================
                // 8. 이미지 시작 Row
                // ============================
                int row1 = startRow;
                double dy1 = offsetY;

                while (row1 < endRow - 1
                        && dy1 >= getRowHeightPixels(sheet, row1)) {
                        dy1 -= getRowHeightPixels(sheet, row1);
                        row1++;
                }

                // ============================
                // 9. 이미지 종료 Row
                // ============================

                int row2 = startRow;
                double dy2 = offsetY + imageHeight;

                while (row2 < endRow - 1
                        && dy2 >= getRowHeightPixels(sheet, row2)) {

                        dy2 -= getRowHeightPixels(sheet, row2);

                        row2++;
                }

                // ============================
                // 10. 이미지 Anchor 설정
                // ============================
                CreationHelper helper = workbook.getCreationHelper();
                ClientAnchor anchor = helper.createClientAnchor();

                anchor.setCol1(col1);
                anchor.setCol2(col2);

                anchor.setRow1(row1);
                anchor.setRow2(row2);

                anchor.setDx1(
                        (int) Math.round(dx1 * Units.EMU_PER_PIXEL)
                );

                anchor.setDx2(
                        (int) Math.round(dx2 * Units.EMU_PER_PIXEL)
                );

                anchor.setDy1(
                        (int) Math.round(dy1 * Units.EMU_PER_PIXEL)
                );

                anchor.setDy2(
                        (int) Math.round(dy2 * Units.EMU_PER_PIXEL)
                );

                anchor.setAnchorType(
                        ClientAnchor.AnchorType.MOVE_DONT_RESIZE
                );


                // ============================
                // 11. 이미지 삽입
                // ============================

                Drawing<?> drawing = sheet.createDrawingPatriarch();

                drawing.createPicture(anchor, pictureIdx);
        }

        private double getRowHeightPixels(
                Sheet sheet,
                int rowIndex
        ) {

                Row row = sheet.getRow(rowIndex);

                if (row != null && row.getZeroHeight()) {
                        return 0;
                }

                double height = row != null
                        ? row.getHeightInPoints()
                        : sheet.getDefaultRowHeightInPoints();

                return height * 96.0 / 72.0;
        }

        private double getColumnWidthPixels(
                Sheet sheet,
                int colIndex
        ) {

                if (sheet.isColumnHidden(colIndex)) {
                        return 0;
                }

                return sheet.getColumnWidthInPixels(colIndex);
        }
}
