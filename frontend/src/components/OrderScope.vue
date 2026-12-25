<!-- Copyright 2026 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ -->
<script setup>
import '../assets/production.css'
import {computed,onMounted,ref} from 'vue'
import AppShell from '../components/AppShell.vue'
import http from '../api/http'
import OrderActions from './OrderActions.vue'
import MetricGrid from '../components/MetricGrid.vue'
import {labelState,remaining,scopedFilter,stateTexts,writable,saveReport} from '../api/production.mjs'

const stateModal=ref(null)
const props=defineProps({admin:Boolean})
const offline=import.meta.env.VITE_DEMO_MODE==='true'
const stats=ref([]), jobs=ref([]), machines=ref([]), checks=ref([])
const loadError=ref(''), pending=ref(false), keyword=ref(''), state=ref(''), center=ref('')
const scope=computed(()=>[...new Set(jobs.value.map(o=>o.workCenter))])
const list=computed(()=>scopedFilter(jobs.value,keyword.value,state.value,center.value))
const focus=ref('orders')
const heading=['订单号','产品编码','产品名称','批号','工作中心','计划数量','合格数量','不良数量','待产合格数','交期','状态','版本']
const keys={PENDING:'待检',PASSED:'合格',FAILED:'不合格',RUNNING:'运行',IDLE:'空闲',MAINTENANCE:'保养',ALARM:'报警'}
const pendingCount=computed(()=>list.value.filter(writable).length)
const warehouseDate=()=>new Intl.DateTimeFormat('sv-SE',{timeZone:'Asia/Shanghai'}).format(new Date())
const date=ref(warehouseDate())
const time=t=>t?t.slice(0,16).replace('T',' '):'—'

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function fetchOrders(){
  if(pending.value)return
  pending.value=true
  loadError.value=''
  jobs.value=[]
  checks.value=[]
  machines.value=[]
  stats.value=[]
  try{
    if(offline){
      const mock=await import('../api/mock')
      jobs.value=mock.workOrders.map(o=>({id:o.id,orderNo:o.no,productCode:o.code,productName:o.product,
        batchNo:o.batch,workshop:o.workshop,workCenter:o.center,plannedQty:o.plan,completedQty:o.done,
        defectQty:o.defect,dueDate:o.due,progress:Math.round(o.done/o.plan*100),status:o.status}))
      return
    }
    const {data}=await http.get(props.admin?'/admin/dashboard':'/shopfloor/dashboard')
    if(!data.success)throw new Error(data.message)
    const work=data.data
    jobs.value=work.workOrders
    machines.value=work.equipment
    checks.value=work.inspections
    stats.value=work.metrics.map(m=>[m.label,m.value,m.hint,m.tone])
    date.value=warehouseDate()
    if(!scope.value.includes(center.value))center.value=''
  }catch(e){loadError.value=e.response?.data?.message||e.message||'获取工单失败'}
  finally{pending.value=false}
}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function exportOrders(){
  if(!list.value.length)return
  saveReport([heading,...list.value.map(w=>[w.orderNo,w.productCode,w.productName,w.batchNo,w.workCenter,
    w.plannedQty,w.completedQty,w.defectQty,remaining(w),w.dueDate,labelState(w.status),w.revision])],
    'aps-orders-'+date.value+'.csv')
}
onMounted(fetchOrders)
</script>
<template>
  <AppShell :mode="admin?'admin':'shopfloor'">
    <main class="aps-work">
      <div class="aps-title">
        <h1>{{admin?'计划订单':'班组工作台'}}</h1>
        <button @click="fetchOrders" :disabled="pending">刷新</button>
        <button @click="exportOrders" v-if="focus==='orders'" :disabled="!list.length">导出工单 CSV</button>
      </div>
      <p role="alert" v-if="loadError">{{loadError}}</p>
      <p role="status" v-else-if="pending">正在读取生产现场…</p>
      <p role="status" v-if="offline">样例数据 · 禁止报工</p>
      <OrderActions ref="stateModal" v-if="admin&&!offline" @reload="fetchOrders"/>
      <MetricGrid v-if="stats.length" :items="stats"/>
      <div class="aps-switch">
        <button v-for="[id,title,total] in [['orders','工单',jobs.length],['machines','设备',machines.length],['checks','最近质检',checks.length]]"
          :key="id" :class="{chosen:focus===id}" :aria-pressed="focus===id" @click="focus=id">{{title}}（{{total}}）</button>
      </div>
      <section class="aps-block" v-if="focus==='orders'">
        <div class="aps-bar">
          <input v-model="keyword" aria-label="搜索生产工单" type="search" placeholder="计划编号、产品、批号" maxlength="90">
          <select aria-label="工作中心" v-model="center"><option value="">全部工作中心</option><option v-for="g in scope" :key="g">{{g}}</option></select>
          <select aria-label="工单状态" v-model="state"><option value="">全部状态</option><option v-for="(title,key) in stateTexts" :value="key" :key="key">{{title}}</option></select>
          <button @click="keyword=state=center=''">重置筛选</button>
          <span>显示 {{list.length}} 条 · 可报工 {{pendingCount}} 条</span>
        </div>
        <div class="aps-table"><table>
          <thead><tr><th>工单 / 批号</th><th>产品 / 编码</th><th>车间 / 工作中心</th><th>计划</th><th>已合格</th><th>不良</th><th>剩余</th><th>交期</th><th>进度</th><th>状态</th><th v-if="!offline">操作</th></tr></thead>
          <tbody><tr v-for="w in list" :key="w.id">
            <td>{{w.orderNo}}<small>{{w.batchNo}}</small></td>
            <td>{{w.productName}}<small>{{w.productCode}}</small></td>
            <td>{{w.workshop}}<small>{{w.workCenter}}</small></td>
            <td>{{w.plannedQty}}</td><td>{{w.completedQty}}</td><td>{{w.defectQty}}</td><td>{{remaining(w)}}</td>
            <td :class="{overdue:w.dueDate<date&&w.status!=='COMPLETED'}">{{w.dueDate}}</td>
            <td>{{w.progress}}%</td><td>{{labelState(w.status)}}</td>
            <td v-if="admin&&!offline">
              <button type="button" v-if="stateModal?.allowed" @click="stateModal.verify(w)">{{w.status==='COMPLETED'?'查看记录':w.status==='PAUSED'?'恢复 / 记录':'暂停 / 记录'}}</button>
              <span v-else>只读</span>
            </td>
            <td v-else-if="!offline"><router-link :to="{path:'/shopfloor/report',query:{job:String(w.id)}}">{{writable(w)?'报工':'核对流水'}}</router-link></td>
          </tr>
          <tr v-if="!pending&&!list.length"><td colspan="11">未找到匹配工单</td></tr></tbody>
        </table></div>
      </section>
      <section class="aps-block" v-if="focus==='machines'">
        <div class="aps-table"><table><thead><tr><th>设备编码</th><th>设备名称</th><th>工作中心</th><th>状态</th><th>OEE</th><th>最近心跳</th></tr></thead>
          <tbody><tr v-for="m in machines" :key="m.code"><td>{{m.code}}</td><td>{{m.name}}</td><td>{{m.workCenter}}</td>
            <td>{{keys[m.status]||m.status}}</td><td>{{m.oee}}%</td><td>{{time(m.lastHeartbeat)}}</td></tr>
            <tr v-if="!machines.length"><td colspan="6">暂无设备记录</td></tr></tbody>
        </table></div>
      </section>
      <section v-if="focus==='checks'" class="aps-block">
        <div class="aps-table"><table><thead><tr><th>检验单</th><th>工单</th><th>产品</th><th>类别</th><th>抽样</th><th>不良</th><th>结论</th><th>质检员</th></tr></thead>
          <tbody><tr v-for="c in checks" :key="c.inspectionNo"><td>{{c.inspectionNo}}</td><td>{{c.orderNo}}</td><td>{{c.productName}}</td>
            <td>{{c.inspectionType}}</td><td>{{c.sampleQty}}</td><td>{{c.defectQty}}</td><td>{{keys[c.result]||c.result}}</td><td>{{c.inspector}}</td></tr>
            <tr v-if="!checks.length"><td colspan="8">暂无质检记录</td></tr>
          </tbody>
        </table></div>
      </section>
    </main>
  </AppShell>
</template>
