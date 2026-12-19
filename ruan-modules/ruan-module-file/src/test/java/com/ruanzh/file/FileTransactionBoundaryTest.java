package com.ruanzh.file;

import com.ruanzh.file.controller.FileController;
import com.ruanzh.file.service.FileUploadTxService;
import com.ruanzh.file.service.impl.FileServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 事务注解边界：Web 层不得再开事务，事务只存在于应用层编排/DB 写入服务。
 *
 * @author ruanzh
 * @since 1.0
 */
class FileTransactionBoundaryTest {

    @Test
    void controllerUploadMethodsHaveNoTransaction() throws Exception {
        Method upload = FileController.class.getMethod(
                "upload", MultipartFile.class, UUID.class, UUID.class);
        Method uploadBatch = FileController.class.getMethod("uploadBatch", List.class, UUID.class);

        assertNull(upload.getAnnotation(Transactional.class));
        assertNull(uploadBatch.getAnnotation(Transactional.class));
    }

    @Test
    void transactionIsOnApplicationWriteServiceNotOnStoragePreparation() throws Exception {
        Method persistAndBind = FileUploadTxService.class.getMethod(
                "persistAndBind", List.class, UUID.class, UUID.class);
        Method prepareUpload = FileServiceImpl.class.getMethod(
                "prepareUpload", MultipartFile.class, UUID.class, String.class);

        assertNotNull(persistAndBind.getAnnotation(Transactional.class));
        assertNull(prepareUpload.getAnnotation(Transactional.class));
    }

    @Test
    void deletePathsKeepRollbackForException() throws Exception {
        assertNotNull(FileServiceImpl.class.getMethod("deleteFile", UUID.class)
                .getAnnotation(Transactional.class));
        assertNotNull(FileServiceImpl.class.getMethod("cleanOrphanFiles")
                .getAnnotation(Transactional.class));
    }
}
