/* Copyright 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd. · https://www.zhuatech.cn/ */
import {test} from 'node:test'
import assert from 'node:assert/strict'
import {buildReport,requestIdentity,writable,scopedFilter,csvFile} from '../src/api/production.mjs'

const job={status:'RUNNING',revision:9,orderNo:'J-1',completedQty:48,plannedQty:75,defectQty:3,batchNo:'Lot-5',workCenter:'AV'}
const form={operationName:'压铸',goodQty:10,defectQty:0,minutes:56}
test('工单还可报 27 件，拒绝溢出和负数',()=>{
  assert.equal(buildReport(job,{...form,goodQty:27}).expectedRevision,9)
  for (const x of [28,-2,'25.5','23e1',null,'+2','3c','6\n9'])assert.throws(()=>buildReport(job,{...form,goodQty:x}))
})
test('只报不良不允许空记录',()=>{
  assert.equal(buildReport(job,{...form,goodQty:0,defectQty:1}).defectQty,1)
  assert.throws(()=>buildReport(job,{...form,goodQty:0}))
})
test('未下达或暂停不能报工',()=>{
  for(const status of ['COMPLETED','PAUSED','UNKNOWN'])assert.equal(writable({...job,status}),false)
  assert.equal(writable({...job,status:'RELEASED'}),true)
  assert.equal(writable({...job,revision:null}),false)
})
test('工时按分钟精确填报',()=>{
  for(const minutes of [-1,0,15.5,1441,null,''])assert.throws(()=>buildReport(job,{...form,minutes}))
})
test('组合过滤保留工单编号与批号',()=>{
 assert.deepEqual(scopedFilter([job],'lot-5','RUNNING','AV'),[job])
 assert.equal(scopedFilter([job],'lot-5','RUNNING','AV2').length,0)
 assert.equal(scopedFilter([job],'J-1','PAUSED','AV').length,0)
})
test('提交编号独立，导出 CSV 防止公式误解析',()=>{
 assert.match(requestIdentity(),/^[a-f\d]{32}$/)
 assert.notEqual(requestIdentity(),requestIdentity())
 assert.ok(csvFile([[' =1','+SUM(M)','"甲"\n乙']]).includes('"\' =1","\'+SUM(M)","""甲""\n乙"'))
})
