import { Router } from "express";
import { getJobResult, getJobStatus } from "../controllers/jobs.controller.js";

const router = Router();

router.get("/job/:jobId", getJobStatus);
router.get("/job/:jobId/result", getJobResult);

export default router;

