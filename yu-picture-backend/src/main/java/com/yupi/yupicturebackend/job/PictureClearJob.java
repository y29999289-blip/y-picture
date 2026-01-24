package com.yupi.yupicturebackend.job;

import com.yupi.yupicturebackend.model.entity.Picture;
import com.yupi.yupicturebackend.service.impl.PictureServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 图片清理定时任务
 */
@Slf4j
@Component
public class PictureClearJob {

    @Resource
    private PictureServiceImpl pictureService;

    /**
     * 每天凌晨2点执行清理回收站中超过30天的图片
     * cron表达式：0 0 2 * * ? 表示每天凌晨2点执行
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void clearRecycledPictures() {
        log.info("开始清理回收站中超过30天的图片");
        
        try {
            // 查询回收站中（isDelete = 1）且更新时间在30天前的图片
            LocalDateTime thirtyDaysAgo = LocalDateTime.now().minus(30, ChronoUnit.DAYS);
            
            // 使用自定义SQL查询，绕过逻辑删除限制
            List<Picture> oldPictures = pictureService.getBaseMapper().selectRecycledPicturesOlderThanDays(30);
            
            log.info("查询到需要清理的图片数量：{}", oldPictures.size());
            
            // 遍历列表，调用无鉴权删除方法进行处理
            int successCount = 0;
            int failCount = 0;
            
            for (Picture picture : oldPictures) {
                boolean success = pictureService.doPhysicalDelete(picture.getId());
                if (success) {
                    successCount++;
                } else {
                    failCount++;
                }
            }
            
            log.info("清理回收站图片完成，成功：{} 张，失败：{} 张", successCount, failCount);
        } catch (Exception e) {
            log.error("清理回收站图片任务执行失败", e);
        }
    }
}
