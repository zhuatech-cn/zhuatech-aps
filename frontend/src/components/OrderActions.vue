<!-- Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn -->
<script setup>
import {computed,ref} from 'vue'
import http from '../api/http'
import {labelState} from '../api/production.mjs'
import {useAuthStore} from '../stores/auth'
const emit=defineEmits(['reload'])
const history=ref([]), selected=ref(null), form=ref(), locked=ref(false), loading=ref(false)
const info=ref(''), message=ref(''), reason=ref(''), auth=useAuthStore()
const allowed=computed(()=>['PLANNER','ADMIN'].includes(auth.user?.role))
const transition = computed(()=>selected.value?.status==='PAUSED'?'RESUME':'PAUSE')
const title = computed(()=>transition.value==='PAUSE'?'暂停工单':'恢复工单')
const endpoint = computed(()=>'/admin/work-orders/'+selected.value?.id+'/transitions')
const pending=ref(false)
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function verify(row) {
  if(!allowed.value||loading.value||form.value.open)return
  history.value=[]
  info.value=''
  reason.value=''
  locked.value=false
  selected.value=row
  form.value.showModal()
  loading.value=true
  try {
    const {data}=await http.get(endpoint.value)
    if(!data.success)throw Error(data.message)
    history.value=data.data
  } catch(e) {
    info.value=e.response?.data?.message||'暂时无法获取调整记录'
    locked.value=true
  } finally { loading.value=false }
}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function apply(){
  if(!allowed.value||pending.value||locked.value||loading.value||!reason.value.trim()||selected.value.status==='COMPLETED')return
  pending.value=true
  try {
    const {data}=await http.post(endpoint.value,{expectedRevision:selected.value.revision,reason:reason.value.trim(),action:transition.value})
    if(!data.success)throw Error(data.message)
    message.value=selected.value.orderNo+' · '+labelState(data.data.nextState)+' · 版本 '+data.data.revision
    form.value.close()
    emit('reload')
  }catch(e){
    info.value=e.response?.data?.message || e.message
    if(e.response?.status!==400)locked.value=true
  }finally{pending.value=false}
}
defineExpose({verify,allowed})
</script>
<template>
  <p v-if="message" role="status" class="positive">{{message}}</p>
  <dialog ref="form" aria-labelledby="decision-header" @cancel="(pending||loading)&&$event.preventDefault()">
    <form @submit.prevent="apply">
      <div class="aps-title">
        <h2 id="decision-header">调度记录 · {{selected?.orderNo}}</h2>
        <button type="button" :disabled="pending||loading" @click="form.close()">关闭</button>
      </div>
      <p v-if="selected">{{selected.productName}} · {{selected.workCenter}} · {{labelState(selected.status)}} · 已合格 {{selected.completedQty}} / {{selected.plannedQty}}</p>
      <p v-if="loading">正在读取调整记录…</p>
      <p v-if="info" role="alert">{{info}}</p>
      <template v-if="selected && selected.status!=='COMPLETED' && !locked && !loading">
        <label>{{title}}原因
          <input aria-label="调度原因" v-model.trim="reason" maxlength="200" required autocomplete="off" placeholder="填写物料、设备或排程调整原因">
        </label>
        <p v-if="transition==='PAUSE'">暂停期间不能新增报工，已报进度不变。</p>
        <p v-else>恢复后状态：{{selected.completedQty || selected.defectQty ? '生产中':'已下达'}}</p>
        <button type="submit" class="aps-submit" :disabled="!reason.trim()||pending">{{pending?'提交中…':title}}</button>
      </template>
      <button type="button" v-if="locked" @click="form.close(); emit('reload')">关闭并刷新</button>
      <h3>状态变更 · 最近 100 次</h3>
      <p v-if="!loading&&!history.length&&!locked">暂无调整记录</p>
      <ol>
        <li v-for="item in history" :key="item.id">
          {{labelState(item.priorState)}} → {{labelState(item.nextState)}} · 版本 {{item.revision}}
          <small>{{item.modifiedAt.slice(0,19).replace('T',' ')}}　{{item.username}}</small>
          {{item.reason}}
        </li>
      </ol>
    </form>
  </dialog>
</template>
<style scoped>
dialog{padding:20px;width:min(490px,94vw);max-height:82dvh;overflow:auto;background:#fff;color:#20354c;border:1px solid #c5d2df}
dialog::backdrop{background:rgba(20,37,58,.35)}
dialog input{width:100%}
dialog li{padding:8px 0;border-top:1px solid #dde5ef;overflow-wrap:anywhere}
dialog ol{list-style:none;padding:0}
dialog h3{font-size:15px;margin-top:15px}
</style>
