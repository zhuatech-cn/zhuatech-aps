<!-- Copyright 2026 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ -->
<script setup>
import '../../assets/production.css'
import {computed, onMounted, reactive, ref} from 'vue'
import {useRoute, useRouter} from 'vue-router'
import AppShell from '../../components/AppShell.vue'
import http from '../../api/http'
import {useAuthStore} from '../../stores/auth'
import {buildReport,requestIdentity,writable,remaining,labelState} from '../../api/production.mjs'
const auth=useAuthStore(),route=useRoute(),router=useRouter()
const demo=import.meta.env.VITE_DEMO_MODE==='true'
const jobId=ref(''), jobs=ref([]), ledger=ref(null), receipt=ref(null)
const loading=ref(false), writing=ref(false), error=ref(''), notice=ref(''), blocked=ref(false)
const candidate=ref(null), confirms=ref(false), draft=reactive(blank())
const selected=computed(()=>jobs.value.find(j=>String(j.id)===jobId.value))
const ok=computed(()=>writable(selected.value)&&!loading.value&&!demo&&!blocked.value&&!writing.value&&ledger.value)
const pendingKey=computed(()=> 'aps-pending:'+auth.user?.username+':'+jobId.value)
const time=val=>val?val.slice(0,19).replace('T',' '):'—'
const message=e=>e.response?.data?.message||e.message||'获取失败，请重试'
let ticket=0

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function blank(){return {operationName:'',goodQty:'',defectQty:0,minutes:'',remark:''}}

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function load(keep=jobId.value||route.query.job){
  loading.value=true
  error.value=''
  if(demo){
    jobs.value=[]
    notice.value='离线展示模式不允许写入报工，请连接在线服务。'
    loading.value=false
    return
  }
  try{
    jobs.value=(await http.get('/shopfloor/dashboard')).data.data.workOrders
    jobId.value=String(jobs.value.find(j=>String(j.id)===String(keep))?.id ??
      (keep?'':jobs.value.find(writable)?.id??jobs.value[0]?.id??''))
    blocked.value=false
    ledger.value=null
    if(!jobId.value&&keep)throw Error('工单不在当前工作中心，请重新选择')
    if(jobId.value)await readLedger(1)
  }catch(e){error.value=message(e);blocked.value=true}
  finally{loading.value=false}
}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function readLedger(page){
  const n=++ticket
  const id=jobId.value
  ledger.value=null
  if(!id)return
  error.value=''
  try{
    const pageData=(await http.get('/shopfloor/work-orders/'+id+'/reports',{params:{page}})).data.data
    if(n!==ticket||jobId.value!==id)return
    ledger.value=pageData
    if(pageData.revision!==selected.value?.revision){
      blocked.value=true
      error.value='明细已更新，请核对工单后刷新。'
    }
  }catch(e){if(ticket===n)error.value=message(e)}
}

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function switchJob(){
  Object.assign(draft,blank())
  candidate.value=null
  receipt.value=null
  notice.value=''
  blocked.value=false
  feedbackReset()
  router.replace({path:route.path,query:jobId.value?{job:jobId.value}:{}})
  await readLedger(1)
}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function feedbackReset(){
  error.value=''
  confirms.value=false
}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function prepare(){
  if (!ok.value || candidate.value) return
  feedbackReset()
  notice.value=''
  try {
    const payload=buildReport(selected.value,draft)
    const oldRef=sessionStorage.getItem(pendingKey.value)
    candidate.value={key:oldRef||requestIdentity(),payload,job:jobId.value,prior:!!oldRef}
  }catch(e){ error.value=e.message }
}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function commit(){
  if(writing.value||!candidate.value||!confirms.value||!ok.value)return
  const current=candidate.value
  if(current.pending && !navigator.onLine){
    error.value='网络已断开，请恢复联网后重试原请求。'
    return
  }
  if(current.job!==jobId.value || current.payload.expectedRevision!==selected.value.revision)return
  writing.value=true
  error.value=''
  try{
    sessionStorage.setItem(pendingKey.value,current.key)
    const {data}=await http.post('/shopfloor/work-orders/'+current.job+'/reports',current.payload,
      {headers:{'Idempotency-Key':current.key}})
    if(!data.success||!data.data?.reportId)throw new Error('未收到流水号，请核对后重试')
    receipt.value=data.data
    notice.value=(data.data.replay?'已核实原流水，未重复累计':'报工已入账')+' · 流水 '+receipt.value.reportId+
      ' · 本次合格 '+current.payload.goodQty+' 件 / 不良 '+current.payload.defectQty+' 件'
    sessionStorage.removeItem(pendingKey.value)
    candidate.value=null
    confirms.value=false
    Object.assign(draft,blank())
    await load(current.job)
  }catch(e){
    const code=e.response?.status
    if([400,401,403,409].includes(code)) {
      candidate.value=null
      confirms.value=false
      if(code===409)blocked.value=true
      if(code===400)sessionStorage.removeItem(pendingKey.value)
      error.value=code===409?'工单版本或提交编号有冲突，先刷新并核对流水，再开始新提交。':message(e)
    }else{
      error.value='未确认服务器结果，请使用原编号重试。'+message(e)
    }
  }finally{writing.value=false}
}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function verify(){
  if(writing.value)return
  if(!jobId.value){ await load(); return }
  if(sessionStorage.getItem(pendingKey.value)&& !confirm('请先确认最近的报工流水。清除本次重试编号后，下一次报工将作为新记录，确定继续吗？'))return
  sessionStorage.removeItem(pendingKey.value)
  candidate.value=null
  feedbackReset()
  notice.value=''
  await load()
}
onMounted(()=>load())
</script>
<template>
  <AppShell mode="shopfloor">
    <main class="aps-work">
      <div class="aps-title"><h1>计划反馈</h1><router-link to="/shopfloor">返回班组工作台</router-link></div>
      <div class="aps-bar">
        <label>生产工单
          <select v-model="jobId" aria-label="生产工单" :disabled="!!candidate||loading||writing" @change="switchJob">
            <option value="" disabled>选择工单</option>
            <option v-for="o in jobs" :key="o.id" :value="String(o.id)">{{o.orderNo}} · {{o.productName}} · {{labelState(o.status)}}</option>
          </select>
        </label>
        <button :disabled="loading||writing" @click="verify">{{loading?'读取中…':'刷新工单与流水'}}</button>
      </div>
      <p v-if="notice" class="positive" role="status">{{notice}}</p>
      <p v-if="error" role="alert">{{error}}</p>
      <p v-if="!loading&&!jobs.length&&!error&&!demo">本工作中心暂无工单。</p>
      <template v-if="selected">
        <section class="aps-block">
          <div class="aps-title"><h2>{{selected.productName}}</h2><span>{{selected.orderNo}}　{{labelState(selected.status)}}</span></div>
          <p>{{selected.workshop}} / {{selected.workCenter}} · 批次 {{selected.batchNo}} · 交期 {{selected.dueDate}}</p>
          <div class="aps-values">
            <dl v-for="[label,val] in [['计划数',selected.plannedQty],['累计合格',selected.completedQty],['累计不良',selected.defectQty],['剩余计划',remaining(selected)]]" :key="label">
              <dt>{{label}}</dt><dd>{{val}}</dd>
            </dl>
          </div>
        </section>
        <section v-if="writable(selected)" class="aps-block">
          <h2>本次报工</h2>
          <form @submit.prevent="prepare">
            <fieldset :disabled="!ok||!!candidate">
              <label>工序名称<input required v-model.trim="draft.operationName" maxlength="50"></label>
              <label>工时（分钟）<input type="number" min="1" step="1" max="1440" required v-model="draft.minutes"></label>
              <label>本次合格数<input type="number" required step="1" min="0" :max="remaining(selected)" v-model="draft.goodQty"></label>
              <label>本次不良数<input type="number" required step="1" min="0" v-model="draft.defectQty"></label>
              <label class="aps-wide">说明<textarea v-model.trim="draft.remark" rows="2" maxlength="200"></textarea></label>
              <button v-if="!candidate" type="submit" class="aps-submit">核对报工</button>
            </fieldset>
          </form>
          <div v-if="candidate" class="aps-confirm">
            <b>{{selected.orderNo}} / {{candidate.payload.operationName}}</b>
            <p>合格 {{candidate.payload.goodQty}} 件 · 不良 {{candidate.payload.defectQty}} 件 · {{candidate.payload.minutes}} 分钟</p>
            <p>提交后累计合格 {{selected.completedQty + candidate.payload.goodQty}} / {{selected.plannedQty}} 件
              <strong v-if="candidate.payload.goodQty===remaining(selected)">，工单将完工</strong></p>
            <p v-if="candidate.prior">此工单有未确认的请求，将沿用原提交编号。请先核对流水。</p>
            <label><input type="checkbox" v-model="confirms" :disabled="writing"> 已核对工单和数量</label>
            <button type="button" :disabled="writing||!confirms||!ok" class="aps-submit" @click="commit">{{writing?'提交中…':'确认入账'}}</button>
            <button :disabled="writing" @click="candidate=null;confirms=false">返回修改</button>
          </div>
        </section>
        <p v-else>此工单{{labelState(selected.status)}}，暂不可报工。</p>
        <section class="aps-block">
          <div class="aps-title">
            <h2>报工流水</h2><span v-if="ledger">第 {{ledger.page}} 页 · 版本 {{ledger.revision}}</span>
            <button :disabled="!ledger || ledger.page===1 || writing" @click="readLedger(ledger.page-1)">上一页</button>
            <button :disabled="!ledger?.more || writing" @click="readLedger(ledger.page+1)">下一页</button>
          </div>
          <p v-if="ledger&&!ledger.entries.length">当前没有报工流水。</p>
          <div v-if="ledger?.entries.length" class="aps-table">
            <table><thead><tr><th>流水号</th><th>时间</th><th>操作人</th><th>工序</th><th>合格</th><th>不良</th><th>分钟</th><th>累计合格</th><th>报工后状态</th><th>备注</th></tr></thead>
              <tbody><tr v-for="entry in ledger.entries" :key="entry.id">
                <td>{{entry.id}}</td><td>{{time(entry.reportedAt)}}</td><td>{{entry.operatorName}}</td><td>{{entry.operationName}}</td>
                <td>{{entry.goodQty}}</td><td>{{entry.defectQty}}</td><td>{{entry.minutes??'—'}}</td>
                <td>{{entry.totalGood??'—'}}</td><td>{{labelState(entry.decision)||'—'}}</td><td>{{entry.remark}}</td>
              </tr></tbody>
            </table>
          </div>
        </section>
      </template>
    </main>
  </AppShell>
</template>
