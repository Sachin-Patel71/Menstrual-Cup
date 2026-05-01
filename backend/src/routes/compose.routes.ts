import { Router } from "express";
import { createComposeJob } from "../controllers/compose.controller.js";

const router = Router();

router.post("/compose", createComposeJob);

export default router;

