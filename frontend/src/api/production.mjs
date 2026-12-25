/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
export const stateTexts={ RELEASED:'已下达', RUNNING:'生产中', PAUSED:'暂停', COMPLETED:'已完工' }
export const labelState=code=>stateTexts[code] || code
export const writable=order=>Boolean(order && ['RELEASED','RUNNING'].includes(order.status)
  && order.plannedQty>order.completedQty && Number.isSafeInteger(order.revision))
export const remaining=order=>Math.max(0,order.plannedQty-order.completedQty)

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function buildReport(order,values) {
  if(!writable(order))throw new Error('请重新选择可生产的工单')
  const read=(field,title,cap)=>{
    const text=String(values[field]??'').trim()
    if(!/^(?:0|[1-9][0-9]*)$/.test(text) || Number(text)>cap)throw new Error(title+'应为不超过 '+cap+' 的整数')
    return Number(text)
  }
  const goodQty=read('goodQty','合格数',remaining(order))
  const defectQty=read('defectQty','不良数',2147483647-order.defectQty)
  if(!goodQty&&!defectQty)throw new Error('请填写合格数或不良数')
  const minutes=read('minutes','工时（分钟）',1440)
  if(!minutes)throw new Error('工时至少 1 分钟')
  const operationName=String(values.operationName??'').trim()
  const remark=String(values.remark??'').trim()
  if(!operationName || operationName.length>50 || /[\u0000-\u001f]/.test(operationName))
    throw new Error('请输入不超过 50 字的工序')
  if(remark.length>200)throw new Error('备注最多 200 字')
  return {operationName,goodQty,defectQty,remark,minutes,expectedRevision:order.revision}
}

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function requestIdentity(){
  return Array.from(crypto.getRandomValues(new Uint8Array(16)),b=>b.toString(16).padStart(2,'0')).join('')
}

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function csvFile(rows){
  const quote=x=>{
    const original=String(x??'')
    const safe=/^[=+@-]/.test(original.trimStart()) || /^[\r\n\t]/.test(original)?"'"+original:original
    return '"'+safe.replaceAll('"','""')+'"'
  }
  return '\uFEFF'+rows.map(row=>row.map(quote).join(',')).join('\r\n')+'\r\n'
}

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function saveReport(rows,filename){
  const a=document.createElement('a')
  a.href=URL.createObjectURL(new Blob([csvFile(rows)],{type:'text/csv;charset=utf-8'}))
  a.download=filename
  a.click()
  setTimeout(()=>URL.revokeObjectURL(a.href),2200)
}

/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function scopedFilter(rows,query,status,center){
  const key=query.trim().toLowerCase()
  return rows.filter(t=>(!status||status===t.status)&&(!center||center===t.workCenter)&&
    [t.orderNo,t.productCode,t.productName,t.batchNo].some(x=>String(x||'').toLowerCase().includes(key)))
}
