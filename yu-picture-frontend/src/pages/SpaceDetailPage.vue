<template>
  <div id="spaceDetailPage">
    <!-- 空间信息 -->
    <a-flex justify="space-between">
      <h2>{{ space.spaceName }}（{{ SPACE_TYPE_MAP[space.spaceType] }}）</h2>
      <a-space size="middle">
        <a-button
          v-if="canUploadPicture"
          type="primary"
          :href="`/add_picture?spaceId=${id}`"
          target="_blank"
        >
          + 创建图片
        </a-button>
        <a-button
          v-if="canManageSpaceUser"
          type="primary"
          ghost
          :icon="h(TeamOutlined)"
          :href="`/spaceUserManage/${id}`"
          target="_blank"
        >
          成员管理
        </a-button>
        <a-button
          v-if="canManageSpaceUser"
          type="primary"
          ghost
          :icon="h(BarChartOutlined)"
          :href="`/space_analyze?spaceId=${id}`"
          target="_blank"
        >
          空间分析
        </a-button>
        <a-button v-if="canEditPicture" :icon="h(EditOutlined)" @click="doBatchEdit"> 批量编辑</a-button>
        <a-button
          v-if="canDeletePicture"
          :icon="h(DeleteOutlined)"
          type="default"
          @click="isRecycleBinVisible = true"
        >
          回收站
        </a-button>
        <a-tooltip
          :title="`占用空间 ${formatSize(space.totalSize)} / ${formatSize(space.maxSize)}`"
        >
          <a-button
            type="text"
            style="padding: 0"
            @click="navigateToSpaceAnalyze"
          >
            <a-progress
              type="circle"
              :size="42"
              :percent="((space.totalSize * 100) / space.maxSize).toFixed(1)"
            />
          </a-button>
        </a-tooltip>
      </a-space>
    </a-flex>
    <div style="margin-bottom: 16px" />
    <!-- 搜索表单 -->
    <PictureSearchForm :onSearch="onSearch" />
    <div style="margin-bottom: 16px" />
    <!-- 按颜色搜索，跟其他搜索条件独立 -->
    <a-form-item label="按颜色搜索">
      <color-picker format="hex" @pureColorChange="onColorChange" />
    </a-form-item>
    <!-- 图片列表 -->
    <PictureList
      :dataList="dataList"
      :loading="loading"
      :showOp="true"
      :canEdit="canEditPicture"
      :canDelete="canDeletePicture"
      :onReload="fetchData"
    />
    <!-- 分页 -->
    <a-pagination
      style="text-align: right"
      v-model:current="searchParams.current"
      v-model:pageSize="searchParams.pageSize"
      :total="total"
      @change="onPageChange"
    />
    <BatchEditPictureModal
      ref="batchEditPictureModalRef"
      :spaceId="id"
      :pictureList="dataList"
      :onSuccess="onBatchEditPictureSuccess"
    />
    <!-- 回收站弹窗 -->
    <a-modal
      v-model:visible="isRecycleBinVisible"
      title="回收站"
      :footer="null"
      width="90%"
      destroy-on-close
    >
      <!-- 回收站图片列表 -->
      <a-list
        :grid="{ gutter: 16, xs: 1, sm: 2, md: 3, lg: 4, xl: 5 }"
        :data-source="recycleBinList"
        :loading="isRecycleBinLoading"
      >
        <template #renderItem="{ item: picture }">
          <a-list-item style="padding: 0">
            <a-card hoverable style="width: 100%; height: 100%;">
              <template #cover>
                <div style="height: 180px; overflow: hidden; display: flex; align-items: center; justify-content: center; background-color: #f5f5f5;">
                  <img
                    :alt="picture.name"
                    :src="picture.thumbnailUrl ?? picture.url"
                    style="max-height: 100%; max-width: 100%; object-fit: contain"
                  />
                </div>
              </template>
              <a-card-meta :title="picture.name" style="margin-bottom: 8px;">
                <template #description>
                  <div style="display: flex; gap: 4px; margin-top: 4px;">
                    <a-tag color="green" style="font-size: 12px; padding: 0 6px;">
                      {{ picture.category ?? '默认' }}
                    </a-tag>
                  </div>
                </template>
              </a-card-meta>
              <div style="display: flex; gap: 8px; justify-content: center; margin-top: 8px;">
                <a-button size="small" type="primary" @click="handleRestore(picture.id)" style="width: 80px;">
                  恢复
                </a-button>
                <a-popconfirm
                  title="确定要彻底删除这张图片吗？"
                  ok-text="确定"
                  cancel-text="取消"
                  ok-type="danger"
                  @confirm="handleDelete(picture.id)"
                >
                  <a-button size="small" danger style="width: 80px;">
                    彻底删除
                  </a-button>
                </a-popconfirm>
              </div>
            </a-card>
          </a-list-item>
        </template>
      </a-list>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, h, onMounted, ref, watch } from 'vue'
import { getSpaceVoByIdUsingGet } from '@/api/spaceController.ts'
import { message } from 'ant-design-vue'
import {
  listPictureVoByPageUsingPost,
  listRecycleBinPictureByPageUsingPost,
  restorePictureUsingPost,
  physicalDeletePictureUsingPost,
  searchPictureByColorUsingPost,
} from '@/api/pictureController.ts'
import { formatSize } from '@/utils'
import PictureList from '@/components/PictureList.vue'
import PictureSearchForm from '@/components/PictureSearchForm.vue'
import { ColorPicker } from 'vue3-colorpicker'
import 'vue3-colorpicker/style.css'
import BatchEditPictureModal from '@/components/BatchEditPictureModal.vue'
import { BarChartOutlined, DeleteOutlined, EditOutlined, TeamOutlined } from '@ant-design/icons-vue'
import { SPACE_PERMISSION_ENUM, SPACE_TYPE_MAP } from '../constants/space.ts'

interface Props {
  id: string | number
}

const props = defineProps<Props>()
const space = ref<API.SpaceVO>({})

// 通用权限检查函数
function createPermissionChecker(permission: string) {
  return computed(() => {
    return (space.value.permissionList ?? []).includes(permission)
  })
}

// 定义权限检查
const canManageSpaceUser = createPermissionChecker(SPACE_PERMISSION_ENUM.SPACE_USER_MANAGE)
const canUploadPicture = createPermissionChecker(SPACE_PERMISSION_ENUM.PICTURE_UPLOAD)
const canEditPicture = createPermissionChecker(SPACE_PERMISSION_ENUM.PICTURE_EDIT)
const canDeletePicture = createPermissionChecker(SPACE_PERMISSION_ENUM.PICTURE_DELETE)

// -------- 获取空间详情 --------
const fetchSpaceDetail = async () => {
  try {
    const res = await getSpaceVoByIdUsingGet({
      id: props.id,
    })
    if (res.data.code === 0 && res.data.data) {
      space.value = res.data.data
    } else {
      message.error('获取空间详情失败，' + res.data.message)
    }
  } catch (e: any) {
    message.error('获取空间详情失败：' + e.message)
  }
}

onMounted(() => {
  fetchSpaceDetail()
})

// --------- 获取图片列表 --------

// 定义数据
const dataList = ref<API.PictureVO[]>([])
const total = ref(0)
const loading = ref(true)

// 搜索条件
const searchParams = ref<API.PictureQueryRequest>({
  current: 1,
  pageSize: 12,
  sortField: 'createTime',
  sortOrder: 'descend',
})

// 获取数据
const fetchData = async () => {
  loading.value = true
  // 转换搜索参数
  const params = {
    spaceId: props.id,
    ...searchParams.value,
  }
  const res = await listPictureVoByPageUsingPost(params)
  if (res.data.code === 0 && res.data.data) {
    dataList.value = res.data.data.records ?? []
    total.value = res.data.data.total ?? 0
  } else {
    message.error('获取数据失败，' + res.data.message)
  }
  loading.value = false
}

// 页面加载时获取数据，请求一次
onMounted(() => {
  fetchData()
})

// 分页参数
const onPageChange = (page: number, pageSize: number) => {
  searchParams.value.current = page
  searchParams.value.pageSize = pageSize
  fetchData()
}

// 搜索
const onSearch = (newSearchParams: API.PictureQueryRequest) => {
  console.log('new', newSearchParams)

  searchParams.value = {
    ...searchParams.value,
    ...newSearchParams,
    current: 1,
  }
  console.log('searchparams', searchParams.value)
  fetchData()
}

// 按照颜色搜索
const onColorChange = async (color: string) => {
  loading.value = true
  const res = await searchPictureByColorUsingPost({
    picColor: color,
    spaceId: props.id,
  })
  if (res.data.code === 0 && res.data.data) {
    const data = res.data.data ?? []
    dataList.value = data
    total.value = data.length
  } else {
    message.error('获取数据失败，' + res.data.message)
  }
  loading.value = false
}

// ---- 批量编辑图片 -----
const batchEditPictureModalRef = ref()

// 批量编辑图片成功
const onBatchEditPictureSuccess = () => {
  fetchData()
}

// 打开批量编辑图片弹窗
const doBatchEdit = () => {
  if (batchEditPictureModalRef.value) {
    batchEditPictureModalRef.value.openModal()
  }
}

// ---- 回收站功能 -----
// 回收站弹窗状态
const isRecycleBinVisible = ref(false)
// 回收站图片列表
const recycleBinList = ref<API.PictureVO[]>([])
// 回收站加载状态
const isRecycleBinLoading = ref(false)

// 获取回收站数据
const fetchRecycleBinData = async () => {
  isRecycleBinLoading.value = true
  try {
    const res = await listRecycleBinPictureByPageUsingPost({
      spaceId: props.id,
      current: 1,
      pageSize: 20
    })
    if (res.data.code === 0 && res.data.data) {
      recycleBinList.value = res.data.data.records ?? []
    } else {
      message.error('获取回收站数据失败，' + res.data.message)
    }
  } catch (e: any) {
    message.error('获取回收站数据失败：' + e.message)
  } finally {
    isRecycleBinLoading.value = false
  }
}

// 恢复图片
const handleRestore = async (pictureId: number) => {
  try {
    const res = await restorePictureUsingPost({ id: pictureId })
    if (res.data.code === 0) {
      message.success('恢复成功')
      fetchRecycleBinData()
      fetchData()
      fetchSpaceDetail()
    } else {
      message.error('恢复失败')
    }
  } catch (e: any) {
    message.error('恢复失败：' + e.message)
  }
}

// 彻底删除图片
const handleDelete = async (pictureId: number) => {
  try {
    const res = await physicalDeletePictureUsingPost({ id: pictureId })
    if (res.data.code === 0) {
      message.success('已彻底删除')
      fetchRecycleBinData()
      fetchSpaceDetail()
    } else {
      message.error('彻底删除失败')
    }
  } catch (e: any) {
    message.error('彻底删除失败：' + e.message)
  }
}

// 监听回收站弹窗显示状态
watch(() => isRecycleBinVisible.value, (newVal) => {
  if (newVal) {
    fetchRecycleBinData()
  }
})

// 空间 id 改变时，必须重新获取数据
watch(
  () => props.id,
  (newSpaceId) => {
    fetchSpaceDetail()
    fetchData()
  },
)

// 跳转到空间分析页面
const navigateToSpaceAnalyze = () => {
  window.open(`/space_analyze?spaceId=${props.id}`, '_blank')
}
</script>

<style scoped>
#spaceDetailPage {
  margin-bottom: 16px;
}
</style>
