package com.yupi.yupicturebackend;

import com.yupi.yupicturebackend.job.PictureClearJob;
import com.yupi.yupicturebackend.model.entity.Picture;
import com.yupi.yupicturebackend.service.impl.PictureServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import javax.annotation.Resource;
import java.util.List;

/**
 * 图片清理定时任务测试类
 */
@SpringBootTest
@ActiveProfiles("test")
public class PictureClearJobTest {

    @Resource
    private PictureClearJob pictureClearJob;

    @Resource
    private PictureServiceImpl pictureService;

    /**
     * 测试清理回收站中超过30天的图片
     */
    @Test
    public void testClearRecycledPictures() {
        System.out.println("=== 开始测试清理回收站中超过30天的图片 ===");
        
        // 使用自定义SQL查询，绕过逻辑删除限制
        List<Picture> allRecycledPictures = pictureService.getBaseMapper().selectRecycledPicturesOlderThanDays(0);
        System.out.println("清理前回收站中的图片数量：" + allRecycledPictures.size());
        
        // 查询符合条件的图片
        List<Picture> oldPictures = pictureService.getBaseMapper().selectRecycledPicturesOlderThanDays(30);
        System.out.println("符合清理条件的图片数量：" + oldPictures.size());
        if (!oldPictures.isEmpty()) {
            System.out.println("第一个符合条件的图片ID：" + oldPictures.get(0).getId());
        }
        
        // 直接调用定时任务的清理方法
        System.out.println("执行清理操作...");
        pictureClearJob.clearRecycledPictures();
        
        // 再次查询回收站中的图片数量
        List<Picture> afterRecycledPictures = pictureService.getBaseMapper().selectRecycledPicturesOlderThanDays(0);
        System.out.println("清理后回收站中的图片数量：" + afterRecycledPictures.size());
        System.out.println("本次清理的图片数量：" + (allRecycledPictures.size() - afterRecycledPictures.size()));
        
        System.out.println("=== 测试清理回收站图片完成 ===");
    }

    /**
     * 测试清理回收站中超过1天的图片（用于测试）
     */
    @Test
    public void testClearRecycledPicturesWithRecentData() {
        System.out.println("=== 开始测试清理回收站中超过1天的图片 ===");
        
        // 使用自定义SQL查询，绕过逻辑删除限制
        List<Picture> oldPictures = pictureService.getBaseMapper().selectRecycledPicturesOlderThanDays(1);
        System.out.println("符合清理条件的图片数量：" + oldPictures.size());
        if (!oldPictures.isEmpty()) {
            System.out.println("第一个符合条件的图片ID：" + oldPictures.get(0).getId());
            
            // 尝试删除第一张图片
            System.out.println("尝试删除图片ID：" + oldPictures.get(0).getId());
            boolean success = pictureService.doPhysicalDelete(oldPictures.get(0).getId());
            System.out.println("删除图片结果：" + success);
        }
        
        System.out.println("=== 测试清理回收站图片完成 ===");
    }
}
