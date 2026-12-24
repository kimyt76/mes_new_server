package com.jct.mes_new.biz.qc.controller;


import com.jct.mes_new.biz.qc.service.QcDefectDetailService;
import com.jct.mes_new.biz.qc.vo.QcDefectCountVo;
import com.jct.mes_new.biz.qc.vo.QcDefectDetailRequestVo;
import com.jct.mes_new.biz.qc.vo.QcDefectDetailVo;
import com.jct.mes_new.config.common.ApiResponse;
import com.jct.mes_new.config.common.MessageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/qcDefectDetail")
public class QcDefectDetailController {

        private final QcDefectDetailService qcDefectDetailService;
        private final MessageUtil messageUtil;

        @PostMapping("/getDefectTCodeList")
        public List<QcDefectDetailVo> getDefectTCodeList () {
                return qcDefectDetailService.getDefectTCodeList();
        }

        @PostMapping("/getQcDefectList")
        public List<QcDefectDetailVo> getQcDefectList (@RequestBody QcDefectDetailVo vo) {
                return qcDefectDetailService.getQcDefectList(vo);
        }

        @GetMapping("/getQcDefectDetailInfo/{id}")
        public QcDefectDetailRequestVo getQcDefectDetailInfo (@PathVariable("id") Long qcDefectId) {
                return qcDefectDetailService.getQcDefectDetailInfo(qcDefectId);
        }

        @PostMapping(value = "/saveQcDefectDetailInfo",consumes = MediaType.MULTIPART_FORM_DATA_VALUE )
        public ResponseEntity<ApiResponse<Void>> saveQcDefectDetailInfo(
                @RequestPart("data") QcDefectDetailRequestVo vo,
                @RequestPart(value = "file", required = false) MultipartFile file,
                @RequestPart(value = "files", required = false) List<MultipartFile> fileList
        ) {

                qcDefectDetailService.saveQcDefectDetailInfo(vo, file, fileList);
                return ResponseEntity.ok(ApiResponse.ok(messageUtil.get("success.updated")));
        }


        @GetMapping("/deleteDefect/{id}")
        public ResponseEntity<ApiResponse<Void>> deleteDefect (@PathVariable("id") Long qcDefectId) {
                qcDefectDetailService.deleteDefect(qcDefectId);
                return ResponseEntity.ok(ApiResponse.ok(messageUtil.get("success.deleted")));
        }

        @PostMapping("/getQcDefectCount")
        public QcDefectCountVo getQcDefectCount (@RequestBody QcDefectDetailVo vo) {
                return qcDefectDetailService.getQcDefectCount(vo);
        }

        @PostMapping("/defectDetailDownloadExcel")
        public ResponseEntity<byte[]> defectDetailDownloadExcel(@RequestBody QcDefectDetailVo vo) throws Exception {
                byte[] pdf = qcDefectDetailService.defectDetailDownloadExcel(vo);
                return createPdfResponse(pdf, "성적서.pdf");
        }

        private ResponseEntity<byte[]> createPdfResponse(byte[] pdf, String fileName) {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_PDF);
                headers.setContentDisposition(
                        ContentDisposition.inline()
                                .filename(fileName, StandardCharsets.UTF_8)
                                .build()
                );
                return ResponseEntity
                        .ok()
                        .headers(headers)
                        .body(pdf);
        }
}
