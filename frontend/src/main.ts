// #6 Angular 17+ TypeScript
import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';

// #6 Angular 17+ TypeScript
bootstrapApplication(App, appConfig).catch((err) => console.error(err));
